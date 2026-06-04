param(
    [string]$ProjectRoot = "",
    [switch]$SkipDependencyDownload
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

$JdkDownloadUrl = 'https://api.adoptium.net/v3/binary/latest/17/ga/windows/x64/jdk/hotspot/normal/eclipse?project=jdk'
$MavenVersion = '3.9.9'
$MavenDownloadUrl = "https://archive.apache.org/dist/maven/maven-3/$MavenVersion/binaries/apache-maven-$MavenVersion-bin.zip"

function Write-Info([string]$Message) {
    Write-Host "[INFO] $Message" -ForegroundColor Cyan
}

function Write-Ok([string]$Message) {
    Write-Host "[OK]   $Message" -ForegroundColor Green
}

function Write-WarnMsg([string]$Message) {
    Write-Host "[WARN] $Message" -ForegroundColor Yellow
}

function Write-Err([string]$Message) {
    Write-Host "[ERR]  $Message" -ForegroundColor Red
}

function Has-Command([string]$Name) {
    return [bool](Get-Command $Name -ErrorAction SilentlyContinue)
}

function Resolve-ProjectRoot {
    if (-not [string]::IsNullOrWhiteSpace($ProjectRoot)) {
        return (Resolve-Path -LiteralPath $ProjectRoot).Path
    }

    $scriptDir = Split-Path -Parent $PSCommandPath
    return (Resolve-Path -LiteralPath (Join-Path $scriptDir '..')).Path
}

function Get-JavaMajorVersionFromExe([string]$JavaExe) {
    if ([string]::IsNullOrWhiteSpace($JavaExe) -or -not (Test-Path -LiteralPath $JavaExe)) {
        return $null
    }

    $versionText = (& $JavaExe -version 2>&1 | Out-String)
    $match = [regex]::Match($versionText, 'version\s+"(?<major>\d+)(\.(?<minor>\d+))?')
    if (-not $match.Success) {
        return $null
    }

    $major = [int]$match.Groups['major'].Value
    if ($major -eq 1 -and $match.Groups['minor'].Success) {
        return [int]$match.Groups['minor'].Value
    }
    return $major
}

function Get-JavaMajorVersionFromPath {
    if (-not (Has-Command 'java')) {
        return $null
    }

    $javaCommand = Get-Command java -ErrorAction SilentlyContinue
    if ($null -eq $javaCommand) {
        return $null
    }
    return Get-JavaMajorVersionFromExe -JavaExe $javaCommand.Source
}

function Get-JavaHomeFromPath {
    $javaCommand = Get-Command java -ErrorAction SilentlyContinue
    if ($null -eq $javaCommand -or [string]::IsNullOrWhiteSpace($javaCommand.Source)) {
        return $null
    }

    $javaExe = $javaCommand.Source
    if (-not (Test-Path -LiteralPath $javaExe)) {
        return $null
    }

    $binDir = Split-Path -Parent $javaExe
    $homeDir = Split-Path -Parent $binDir
    if ([string]::IsNullOrWhiteSpace($homeDir) -or -not (Test-Path -LiteralPath $homeDir)) {
        return $null
    }

    return $homeDir
}

function Test-JdkHome([string]$JdkHome) {
    if ([string]::IsNullOrWhiteSpace($JdkHome) -or -not (Test-Path -LiteralPath $JdkHome)) {
        return $false
    }

    $javaExe = Join-Path $JdkHome 'bin\java.exe'
    $javacExe = Join-Path $JdkHome 'bin\javac.exe'
    $major = Get-JavaMajorVersionFromExe -JavaExe $javaExe
    return ($null -ne $major -and $major -ge 17 -and (Test-Path -LiteralPath $javacExe))
}

function Get-MavenVersionFromCmd([string]$MvnCmd) {
    if ([string]::IsNullOrWhiteSpace($MvnCmd) -or -not (Test-Path -LiteralPath $MvnCmd)) {
        return $null
    }

    $mvnText = (& $MvnCmd -v 2>&1 | Out-String)
    $match = [regex]::Match($mvnText, 'Apache Maven\s+(?<v>\d+\.\d+(\.\d+)?)')
    if (-not $match.Success) {
        return $null
    }

    return [Version]$match.Groups['v'].Value
}

function Get-MavenVersionFromPath {
    if (-not (Has-Command 'mvn')) {
        return $null
    }

    $mvnCommand = Get-Command mvn -ErrorAction SilentlyContinue
    if ($null -eq $mvnCommand) {
        return $null
    }
    return Get-MavenVersionFromCmd -MvnCmd $mvnCommand.Source
}

function Invoke-FileDownload([string]$Url, [string]$Destination) {
    Write-Info "Downloading $Url"
    [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
    $ProgressPreference = 'SilentlyContinue'

    try {
        Invoke-WebRequest -Uri $Url -OutFile $Destination -UseBasicParsing
    }
    catch {
        throw "Download failed: $Url. Check the network, proxy, or firewall, then rerun install-dev-env.bat."
    }
}

function Expand-FirstDirectoryZip([string]$ZipPath, [string]$TargetDirectory, [string]$TempDirectory) {
    if (Test-Path -LiteralPath $TempDirectory) {
        Remove-Item -LiteralPath $TempDirectory -Recurse -Force
    }
    New-Item -ItemType Directory -Path $TempDirectory -Force | Out-Null

    Expand-Archive -LiteralPath $ZipPath -DestinationPath $TempDirectory -Force
    $rootDir = Get-ChildItem -LiteralPath $TempDirectory -Directory | Select-Object -First 1
    if ($null -eq $rootDir) {
        throw "Zip archive does not contain an installation directory: $ZipPath"
    }

    if (Test-Path -LiteralPath $TargetDirectory) {
        Remove-Item -LiteralPath $TargetDirectory -Recurse -Force
    }
    New-Item -ItemType Directory -Path (Split-Path -Parent $TargetDirectory) -Force | Out-Null
    Move-Item -LiteralPath $rootDir.FullName -Destination $TargetDirectory
    Remove-Item -LiteralPath $TempDirectory -Recurse -Force
}

function Add-UserPathOnce([string]$Directory) {
    $fullPath = (Resolve-Path -LiteralPath $Directory).Path
    $segments = @()

    $userPath = [Environment]::GetEnvironmentVariable('Path', 'User')
    if (-not [string]::IsNullOrWhiteSpace($userPath)) {
        $segments = $userPath -split ';' | Where-Object { -not [string]::IsNullOrWhiteSpace($_) }
    }

    $exists = $segments | Where-Object { $_.TrimEnd('\') -ieq $fullPath.TrimEnd('\') } | Select-Object -First 1
    if ($null -eq $exists) {
        $newPath = if ($segments.Count -eq 0) { $fullPath } else { ($segments + $fullPath) -join ';' }
        [Environment]::SetEnvironmentVariable('Path', $newPath, 'User')
    }

    $currentSegments = $env:Path -split ';' | Where-Object { -not [string]::IsNullOrWhiteSpace($_) }
    $currentExists = $currentSegments | Where-Object { $_.TrimEnd('\') -ieq $fullPath.TrimEnd('\') } | Select-Object -First 1
    if ($null -eq $currentExists) {
        $env:Path = "$fullPath;$env:Path"
    }
}

function Ensure-PortableJdk([string]$ToolsRoot, [string]$CacheRoot) {
    $jdkRoot = Join-Path $ToolsRoot 'jdk-17'
    $javaExe = Join-Path $jdkRoot 'bin\java.exe'
    $localMajor = Get-JavaMajorVersionFromExe -JavaExe $javaExe
    if (($null -ne $localMajor -and $localMajor -ge 17) -and (Test-JdkHome -JdkHome $jdkRoot)) {
        Write-Ok "Portable JDK is ready: $jdkRoot"
        return $jdkRoot
    }

    $pathMajor = Get-JavaMajorVersionFromPath
    if ($null -ne $pathMajor -and $pathMajor -ge 17) {
        $systemJavaHome = Get-JavaHomeFromPath
        if (Test-JdkHome -JdkHome $systemJavaHome) {
            Write-Ok "System JDK is already available (major version: $pathMajor): $systemJavaHome"
            return $systemJavaHome
        }
    }

    Write-Info "JDK 17 was not found. Installing portable JDK 17 into this project..."
    New-Item -ItemType Directory -Path $CacheRoot -Force | Out-Null
    $zipPath = Join-Path $CacheRoot 'jdk-17.zip'
    $tempDir = Join-Path $CacheRoot 'jdk-extract'

    Invoke-FileDownload -Url $JdkDownloadUrl -Destination $zipPath
    Expand-FirstDirectoryZip -ZipPath $zipPath -TargetDirectory $jdkRoot -TempDirectory $tempDir

    $finalMajor = Get-JavaMajorVersionFromExe -JavaExe $javaExe
    if (($null -eq $finalMajor -or $finalMajor -lt 17) -or -not (Test-JdkHome -JdkHome $jdkRoot)) {
        throw "Portable JDK installation finished, but Java 17 verification failed."
    }

    Write-Ok "Portable JDK installed: $jdkRoot"
    return $jdkRoot
}

function Ensure-PortableMaven([string]$ToolsRoot, [string]$CacheRoot) {
    $mavenRoot = Join-Path $ToolsRoot "apache-maven-$MavenVersion"
    $mvnCmd = Join-Path $mavenRoot 'bin\mvn.cmd'
    $localVersion = Get-MavenVersionFromCmd -MvnCmd $mvnCmd
    if ($null -ne $localVersion -and $localVersion -ge [Version]'3.9.0') {
        Write-Ok "Portable Maven is ready: $mavenRoot"
        return $mavenRoot
    }

    $pathVersion = Get-MavenVersionFromPath
    if ($null -ne $pathVersion -and $pathVersion -ge [Version]'3.9.0') {
        Write-Ok "System Maven is already available (version: $pathVersion)."
        return $null
    }

    Write-Info "Maven 3.9+ was not found. Installing portable Maven into this project..."
    New-Item -ItemType Directory -Path $CacheRoot -Force | Out-Null
    $zipPath = Join-Path $CacheRoot "apache-maven-$MavenVersion-bin.zip"
    $tempDir = Join-Path $CacheRoot 'maven-extract'

    Invoke-FileDownload -Url $MavenDownloadUrl -Destination $zipPath
    Expand-FirstDirectoryZip -ZipPath $zipPath -TargetDirectory $mavenRoot -TempDirectory $tempDir

    $finalVersion = Get-MavenVersionFromCmd -MvnCmd $mvnCmd
    if ($null -eq $finalVersion -or $finalVersion -lt [Version]'3.9.0') {
        throw "Portable Maven installation finished, but Maven 3.9+ verification failed."
    }

    Write-Ok "Portable Maven installed: $mavenRoot"
    return $mavenRoot
}

function Resolve-MvnCommand([string]$MavenRoot) {
    if (-not [string]::IsNullOrWhiteSpace($MavenRoot)) {
        return (Join-Path $MavenRoot 'bin\mvn.cmd')
    }

    $mvnCommand = Get-Command mvn -ErrorAction SilentlyContinue
    if ($null -eq $mvnCommand) {
        throw "Maven command was not found after installation."
    }
    return $mvnCommand.Source
}

function Configure-CurrentAndUserEnvironment([string]$JdkRoot, [string]$MavenRoot) {
    if (-not [string]::IsNullOrWhiteSpace($JdkRoot)) {
        $env:JAVA_HOME = $JdkRoot
        [Environment]::SetEnvironmentVariable('JAVA_HOME', $JdkRoot, 'User')
        Add-UserPathOnce -Directory (Join-Path $JdkRoot 'bin')
    }

    if (-not [string]::IsNullOrWhiteSpace($MavenRoot)) {
        $env:MAVEN_HOME = $MavenRoot
        [Environment]::SetEnvironmentVariable('MAVEN_HOME', $MavenRoot, 'User')
        Add-UserPathOnce -Directory (Join-Path $MavenRoot 'bin')
    }
}

function Download-ProjectDependencies([string]$Root, [string]$MvnCmd) {
    if ($SkipDependencyDownload) {
        Write-WarnMsg "Skipping Maven dependency download because -SkipDependencyDownload was set."
        return
    }

    $pomPath = Join-Path $Root 'pom.xml'
    if (-not (Test-Path -LiteralPath $pomPath)) {
        throw "pom.xml not found in project root: $Root"
    }

    Write-Info "Downloading Maven project dependencies. This may take a few minutes on the first run..."
    Push-Location -LiteralPath $Root
    try {
        & $MvnCmd -U dependency:go-offline
        if ($LASTEXITCODE -ne 0) {
            throw "Maven dependency download failed. Check the network, proxy, or Maven repository access."
        }
    }
    finally {
        Pop-Location
    }
    Write-Ok "Maven dependencies are ready."
}

$resolvedRoot = Resolve-ProjectRoot
$toolsRoot = Join-Path $resolvedRoot '.devtools\runtime'
$cacheRoot = Join-Path $resolvedRoot '.devtools\cache'

Write-Info "Starting one-click bootstrap for AI Agent RBAC."
Write-Info "Project root: $resolvedRoot"
Write-Info "Required runtime: JDK 17 + Maven 3.9+ + Maven project dependencies"

New-Item -ItemType Directory -Path $toolsRoot -Force | Out-Null
New-Item -ItemType Directory -Path $cacheRoot -Force | Out-Null

$jdkRoot = Ensure-PortableJdk -ToolsRoot $toolsRoot -CacheRoot $cacheRoot
Configure-CurrentAndUserEnvironment -JdkRoot $jdkRoot -MavenRoot $null

$mavenRoot = Ensure-PortableMaven -ToolsRoot $toolsRoot -CacheRoot $cacheRoot
Configure-CurrentAndUserEnvironment -JdkRoot $null -MavenRoot $mavenRoot

$mvnCmd = Resolve-MvnCommand -MavenRoot $mavenRoot
Download-ProjectDependencies -Root $resolvedRoot -MvnCmd $mvnCmd

Write-Host ""
Write-Host "java -version:"
& java -version
Write-Host ""
Write-Host "mvn -v:"
& $mvnCmd -v

Write-Host ""
Write-Ok "Environment is ready."
Write-Ok "You can now run: mvn spring-boot:run"
Write-Ok "Application URL after startup: http://localhost:8080/login.html"
