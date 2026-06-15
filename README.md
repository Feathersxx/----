# AI Agent RBAC 实验系统

> 一个基于 Spring Boot 3 的课程综合实验项目，用于演示 AI Agent 调用场景下的多租户隔离、JWT 登录、RBAC 授权、策略约束与审计闭环。

- **仓库地址**：https://github.com/Feathersxx/AI-Agent-RBAC
- **作者**：陈浚羽，蔡利辉，张永
- **邮箱**：2460035015cjy@gmail.com

## 项目简介

本项目面向课程设计、权限控制机制验证和答辩演示场景，模拟 AI Agent 被不同租户用户调用时的访问控制流程。系统内置演示数据，可通过静态前端页面完成登录、Agent 调用、鉴权模式切换、策略管理和审计日志查询。

系统支持三种鉴权模式：

| 模式 | 行为 | 演示意义 |
|------|------|----------|
| `auth_only` | 只检查是否登录 | 对照组，可展示“只有认证没有授权”的风险 |
| `rbac_only` | 登录 + 访问范围检查 + 角色权限检查 | 基础安全模式 |
| `full` | `rbac_only` + 策略约束 | 完整模式，可触发限流和时间窗口策略 |

主要功能包括：

- JWT 登录认证与当前用户信息查询
- `tenant-a` 与 `tenant-b` 的多租户隔离
- 用户、角色、权限三层 RBAC 模型
- `request_rate` 限流与 `time_window` 时间窗口策略
- allow / deny 审计日志记录
- 平台管理员清除审计实验记录
- 登录、首页、Agent 调用、策略管理、审计查询静态页面

> Agent 调用为 mock 调用，不会连接真实大模型服务。

## 环境与依赖

### 运行环境

| 项目 | 版本 | 说明 |
|------|------|------|
| 操作系统 | Windows 10+ / macOS 12+ / Ubuntu 20.04+ | 开发与运行环境 |
| Java | 17 | 项目核心语言版本 |
| Maven | 3.9+ | 依赖管理与构建工具 |
| GPU | 不需要 | 本项目不涉及模型训练或推理加速 |

### 开源程序与第三方依赖

| 依赖名称 | 使用版本 | 下载链接 | 安装方式 | 说明 |
|----------|----------|----------|----------|------|
| JDK | 17 | https://adoptium.net/temurin/releases/ | 官方安装包或包管理器 | Java 运行环境 |
| Maven | 3.9+ | https://maven.apache.org/download.cgi | 官方压缩包或包管理器 | 项目构建工具 |
| Spring Boot | 3.2.6 | https://spring.io/projects/spring-boot | Maven 自动下载 | Web、Security、JPA 基础框架 |
| H2 Database | 随 `pom.xml` 解析 | https://www.h2database.com/ | Maven 自动下载 | 内存数据库与 H2 控制台 |
| JJWT | 0.11.5 | https://github.com/jwtk/jjwt | Maven 自动下载 | JWT 生成与校验 |

> 版本号以 `pom.xml` 中声明为准，避免使用“最新版”导致依赖兼容问题。

### Python / Maven / npm 依赖

本项目是 Java Maven 项目，不需要 Python 或 npm 依赖。

依赖清单文件：

- Java -> `pom.xml`（已包含在本仓库中）

安装或预下载依赖：

```bash
mvn -U dependency:go-offline
```

Windows 用户也可以直接双击项目根目录的 `install-dev-env.bat`，脚本会调用 `scripts/bootstrap-dev-env.ps1` 自动准备 JDK 17、Maven 3.9+ 并预下载依赖。

## 配置说明

### 数据库配置

项目默认使用 H2 内存数据库，无需单独安装 MySQL、PostgreSQL 或 Redis。数据库配置位于 `src/main/resources/application.yml`：

```yaml
spring:
  datasource:
    url: jdbc:h2:mem:ai_agent_rbac_db;MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE
    driver-class-name: org.h2.Driver
    username: sa
    password:

  h2:
    console:
      enabled: true
      path: /h2-console
```

H2 控制台连接信息：

```text
JDBC URL: jdbc:h2:mem:ai_agent_rbac_db
User Name: sa
Password: 留空
```

> **安全提示**：`app.jwt.secret` 当前为实验默认值。若部署到非本地演示环境，请改为长度足够的随机密钥，并通过环境变量或外部配置管理。

### 其他关键配置

| 配置项 | 默认值 | 说明 | 配置文件路径 |
|--------|--------|------|--------------|
| `server.port` | 8080 | 服务端口 | `src/main/resources/application.yml` |
| `spring.jpa.hibernate.ddl-auto` | `update` | 根据实体自动更新表结构 | `src/main/resources/application.yml` |
| `spring.jpa.show-sql` | `true` | 控制台输出 SQL | `src/main/resources/application.yml` |
| `logging.level.org.springframework.security` | `INFO` | Spring Security 日志级别 | `src/main/resources/application.yml` |
| `app.jwt.expiration-seconds` | 7200 | JWT 有效期，单位为秒 | `src/main/resources/application.yml` |

如果 8080 端口被占用，可以临时改端口运行：

```bash
mvn spring-boot:run -Dspring-boot.run.arguments="--server.port=8081"
```

## 数据集

### 数据集说明

本项目不依赖外部训练集、测试集或大体积数据文件。演示所需的租户、用户、角色、权限、Agent 与策略数据由 `DataInitializer` 在应用启动时自动初始化到 H2 内存数据库。

默认账号密码均为：

```text
password123
```

| 用户名 | 范围 | 角色 | 已绑定权限 | 能力边界 |
|--------|------|------|------------|----------|
| `admin` | 平台级，跨所有租户 | `platform_admin` | `agent:invoke`、`agent:manage`、`policy:manage`、`audit:read`、`user:manage`、`authz:mode:manage` | 管理鉴权模式、跨租户管理策略、查看全局审计、调用所有租户 Agent |
| `alice` | `tenant-a` | `caller_user` | `agent:invoke` | 只能调用 `tenant-a` 的 Agent，例如 `agent-a` |
| `bob` | `tenant-b` | `caller_user` | `agent:invoke` | 只能调用 `tenant-b` 的 Agent，例如 `agent-b` |
| `tenantAAdmin` | `tenant-a` | `tenant_admin` | `user:manage`、`agent:manage`、`policy:manage`、`audit:read` | 管理和查看 `tenant-a` 范围内的策略与审计，不能跨到 `tenant-b` |
| `auditorA` | `tenant-a` | `auditor` | `audit:read` | 只能查看 `tenant-a` 的审计日志 |
| `guestA` | `tenant-a` | 无角色 | 无 | 可登录但无业务权限，用于演示 `permission_denied` |

### 数据集下载与放置

无需下载或放置额外数据集。

如需扩展演示数据，建议直接修改 `src/main/java/com/example/aiagentrbac/config/DataInitializer.java`，或新增数据库初始化脚本，并确保不提交真实用户隐私信息、真实业务密钥或生产数据。

## 快速开始

```bash
# 1. 克隆仓库
git clone https://github.com/Feathersxx/AI-Agent-RBAC.git
cd AI-Agent-RBAC

# 2. 安装或预下载依赖
mvn -U dependency:go-offline

# 3. 启动项目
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

## 项目结构

```text
AI-Agent-RBAC/
├── src/main/java/com/example/aiagentrbac
│   ├── config        # 安全配置与初始化数据
│   ├── controller    # REST API
│   ├── dto           # 请求/响应对象
│   ├── entity        # JPA 实体
│   ├── exception     # 统一异常处理
│   ├── repository    # 数据访问层
│   ├── security      # JWT 与 Spring Security
│   └── service       # 认证、鉴权、策略、审计核心逻辑
├── src/main/resources
│   ├── application.yml
│   └── static        # 演示前端页面
├── src/test/java     # 集成测试
├── scripts           # 环境安装脚本
├── install-dev-env.bat
├── pom.xml
└── README.md
```

## 演示步骤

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
11. 打开策略管理页，为 `tenant-a` 的 `agent:invoke` 添加 `request_rate` 策略

```json
{
  "windowSeconds": 60,
  "maxRequests": 3
}
```

12. 使用 `alice` 连续调用 `agent-a` 4 次，前 3 次放行，第 4 次触发 `rate_limited`
13. 打开审计日志页，查看 allow / deny、reason 与 authzMode

## 常用 API

登录并获取 token：

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"password123"}'
```

切换鉴权模式：

```bash
curl -X PUT http://localhost:8080/api/authz/mode \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <admin-token>" \
  -d '{"mode":"full"}'
```

核心接口：

| 功能 | 方法 | 路径 |
|------|------|------|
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
