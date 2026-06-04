# AI Agent RBAC 实验系统

一个基于 Spring Boot 3 的课程综合实验项目，用于演示 AI Agent 调用场景下的访问控制闭环。系统内置多租户、JWT 登录、RBAC 授权、策略约束和审计日志，适合作为权限控制机制验证、课程答辩演示或二次开发样例。

> Agent 调用是 mock 调用，不会连接真实大模型服务。

## 功能概览

- JWT 登录认证与当前用户信息查询
- 租户隔离：`tenant-a` 与 `tenant-b` 互相隔离
- RBAC：用户、角色、权限三层模型
- 三种鉴权模式：`auth_only`、`rbac_only`、`full`
- 策略约束：`request_rate` 限流、`time_window` 时间窗口
- 审计日志：记录 allow / deny、reason、authzMode、资源和客户端信息
- 实验记录清理：平台管理员可在首页一键清除审计实验记录
- 静态演示页面：登录、Agent 调用、策略管理、审计查询
- 自动化实验脚本：批量切换模式、执行用例并导出 CSV/Markdown 结果

## 技术栈

- Java 17
- Spring Boot 3.2.6
- Spring Security
- Spring Data JPA
- H2 内存数据库
- Maven 3.9+
- HTML / CSS / JavaScript 静态前端
- Python 3.10+（可选，仅运行自动化实验脚本需要）

## 项目结构

```text
.
├─ src/main/java/com/example/aiagentrbac
│  ├─ config        # 安全配置与初始化数据
│  ├─ controller    # REST API
│  ├─ dto           # 请求/响应对象
│  ├─ entity        # JPA 实体
│  ├─ exception     # 统一异常处理
│  ├─ repository    # 数据访问层
│  ├─ security      # JWT 与 Spring Security
│  └─ service       # 认证、鉴权、策略、审计核心逻辑
├─ src/main/resources
│  ├─ application.yml
│  └─ static        # 演示前端页面
├─ src/test/java    # 集成测试
├─ scripts          # 环境安装与实验脚本
├─ install-dev-env.bat
├─ pom.xml
└─ README.md
```

## 安装步骤

### 方式一：Windows 一键准备开发环境

适合没有安装 JDK / Maven 的 Windows 电脑。

1. 双击项目根目录的 `install-dev-env.bat`
2. 脚本会调用 `scripts/bootstrap-dev-env.ps1`
3. 如本机缺少 JDK 17 或 Maven 3.9+，脚本会下载安装到 `.devtools/runtime`
4. 脚本会配置当前终端与用户环境变量，并执行 Maven 依赖预下载
5. 结束后重新打开一个 PowerShell 或命令提示符

验证环境：

```powershell
java -version
mvn -v
```

### 方式二：手动安装

适合 macOS、Linux 或已经有开发环境的 Windows。

1. 安装 JDK 17，并确认 `JAVA_HOME` 指向 JDK 目录
2. 安装 Maven 3.9+
3. 克隆或下载项目后进入项目根目录
4. 预下载依赖：

```bash
mvn -U dependency:go-offline
```

### 可选：安装 Python 脚本依赖

自动化实验脚本需要 `requests`：

```bash
python -m pip install requests
```

## 运行步骤

在项目根目录启动后端：

```bash
mvn spring-boot:run
```

启动成功后访问：

- 登录页：<http://localhost:8080/login.html>
- 首页：<http://localhost:8080/index.html>
- Agent 调用：<http://localhost:8080/agents.html>
- 策略管理：<http://localhost:8080/policies.html>
- 审计日志：<http://localhost:8080/audit.html>
- 健康检查：<http://localhost:8080/health>
- H2 控制台：<http://localhost:8080/h2-console>

H2 控制台连接信息：

```text
JDBC URL: jdbc:h2:mem:ai_agent_rbac_db
User Name: sa
Password: 留空
```

如果 8080 端口被占用，可以临时改端口运行：

```bash
mvn spring-boot:run -Dspring-boot.run.arguments="--server.port=8081"
```

## 默认账号

系统启动时会自动初始化演示数据，所有账号默认密码均为：

```text
password123
```

系统把“可访问范围”和“具体能力”分开：

- `platformAdmin=true` 表示平台级范围，可跨租户访问目标资源。
- 普通租户用户只能访问自己租户内的资源。
- 角色决定具体权限；平台级账号也必须拥有对应角色权限才会通过 RBAC。
- 鉴权模式切换是平台级管理操作，固定要求平台级范围和 `authz:mode:manage` 权限，不受 `auth_only` 演示模式放宽。

| 用户名 | 范围 | 角色 | 已绑定权限 | 能力边界 |
|---|---|---|---|---|
| `admin` | 平台级，跨所有租户 | `platform_admin` | `agent:invoke`、`agent:manage`、`policy:manage`、`audit:read`、`user:manage`、`authz:mode:manage` | 管理鉴权模式、跨租户管理策略、查看全局审计、调用所有租户 Agent |
| `alice` | `tenant-a` | `caller_user` | `agent:invoke` | 只能调用 `tenant-a` 的 Agent，例如 `agent-a` |
| `bob` | `tenant-b` | `caller_user` | `agent:invoke` | 只能调用 `tenant-b` 的 Agent，例如 `agent-b`；用于和 `alice` 对照演示租户隔离 |
| `tenantAAdmin` | `tenant-a` | `tenant_admin` | `user:manage`、`agent:manage`、`policy:manage`、`audit:read` | 管理和查看 `tenant-a` 范围内的策略与审计，不能跨到 `tenant-b` |
| `auditorA` | `tenant-a` | `auditor` | `audit:read` | 只能查看 `tenant-a` 的审计日志 |
| `guestA` | `tenant-a` | 无角色 | 无 | 可登录但无业务权限，用于演示 `permission_denied` |

## 鉴权模式

系统默认模式为 `rbac_only`。

| 模式 | 行为 | 演示意义 |
|---|---|---|
| `auth_only` | 只检查是否登录 | 对照组，可展示“只有认证没有授权”的风险 |
| `rbac_only` | 登录 + 访问范围检查 + 角色权限检查 | 基础安全模式 |
| `full` | `rbac_only` + 策略约束 | 完整模式，可触发限流和时间窗口策略 |

平台管理员可在首页切换模式，也可使用“清除实验记录”按钮清空审计实验记录。

鉴权模式也可通过接口切换：

```bash
curl -X PUT http://localhost:8080/api/authz/mode \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <admin-token>" \
  -d '{"mode":"full"}'
```

## 演示步骤

### 手动演示

1. 启动项目：`mvn spring-boot:run`
2. 打开 <http://localhost:8080/login.html>
3. 使用 `admin / password123` 登录
4. 进入首页，确认当前模式为 `rbac_only`
5. 切换到 `auth_only`
6. 退出后使用 `alice / password123` 登录
7. 打开 Agent 调用页，尝试调用 `agent-b`，观察跨租户调用被放行
8. 重新使用 `admin` 登录，将模式切回 `rbac_only`
9. 使用 `alice` 再次调用 `agent-b`，观察返回 `tenant_denied`
10. 使用 `admin` 切换到 `full`
11. 打开策略管理页，为 `tenant-a` 的 `agent:invoke` 添加 `request_rate` 策略，例如：

```json
{
  "windowSeconds": 60,
  "maxRequests": 3
}
```

12. 使用 `alice` 连续调用 `agent-a` 4 次，前 3 次放行，第 4 次触发 `rate_limited`
13. 打开审计日志页，查看 allow / deny、reason 与 authzMode

### 自动化演示

先启动后端：

```bash
mvn spring-boot:run
```

另开终端运行实验脚本：

```bash
python scripts/run_experiments.py
```

脚本会自动完成：

- 登录 `admin`、`alice`、`bob`、`guestA`
- 依次切换 `auth_only`、`rbac_only`、`full`
- 执行固定的跨租户、无权限、正常调用用例
- 在 `full` 模式创建 `request_rate` 策略并触发限流
- 导出实验结果

输出文件：

```text
results/experiment_results.csv
results/experiment_summary.md
```

如后端地址不是默认值：

```bash
python scripts/run_experiments.py --base-url http://localhost:8081
```

## 常用 API

登录并获取 token：

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"password123"}'
```

核心接口：

| 功能 | 方法 | 路径 |
|---|---|---|
| 登录 | `POST` | `/api/auth/login` |
| 当前用户 | `GET` | `/api/auth/me` |
| 查询鉴权模式 | `GET` | `/api/authz/mode` |
| 切换鉴权模式 | `PUT` | `/api/authz/mode` |
| 权限检查 | `GET` | `/api/authz/check` |
| Agent 列表 | `GET` | `/api/agents` |
| 调用 Agent | `POST` | `/api/agents/{agentId}/invoke` |
| 策略列表 | `GET` | `/api/policies` |
| 新增策略 | `POST` | `/api/policies` |
| 启用/停用策略 | `PATCH` | `/api/policies/{id}/enabled` |
| 删除策略 | `DELETE` | `/api/policies/{id}` |
| 审计日志 | `GET` | `/api/audit/logs` |
| 清除实验记录 | `DELETE` | `/api/audit/logs` |

## 测试

运行全部测试：

```bash
mvn clean test
```

测试覆盖重点：

- 鉴权模式切换与跨租户调用效果
- `full` 模式下 `request_rate` 策略拦截
- 审计日志读取权限和租户隔离
- 平台管理员清除实验记录权限控制

## 打包

```bash
mvn clean package
```

生成的 jar 位于：

```text
target/ai-agent-rbac-0.0.1-SNAPSHOT.jar
```

运行 jar：

```bash
java -jar target/ai-agent-rbac-0.0.1-SNAPSHOT.jar
```

## 上传 GitHub 前检查

本项目已配置 `.gitignore`，正常情况下不要上传以下生成物：

- `target/`
- `.devtools/`
- `results/`
- `__pycache__/`
- `*.class`、`*.jar`、`*.log`

推荐提交前执行：

```bash
mvn clean test
git status --short
```

## 已知边界

- Agent 调用为 mock，不接入真实 AI 服务
- H2 为内存数据库，重启后演示数据会重新初始化
- 当前策略类型聚焦 `request_rate` 与 `time_window`
- 鉴权模式存储在内存中，服务重启后恢复默认 `rbac_only`
