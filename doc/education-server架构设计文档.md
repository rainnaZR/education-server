# education-server 架构设计文档

> 文档位置：`doc/education-server架构设计文档.md`
> 对应仓库：`education-server`（后端独立仓库）
> 技术栈基线：Java 17 + Spring Boot 3.5.16 + MyBatis-Plus 3.5.19

## 1. 项目概述

### 1.1 业务定位

education-server 是教育项目的后端服务，与前端仓库 `education-web` 独立开发、独立部署，通过 `/api` 接口约定联调。

- 管理端即家长端：使用 `ADMIN` 角色登录，后续管理学生、课程、作业等数据；
- 学生端：PC 端与 H5 端共用 `STUDENT` 角色；
- 当前首版范围仅包含**登录基座**：账号密码登录、JWT 鉴权、当前用户信息、退出登录。

### 1.2 关键约束

- 普通 token 登录，无状态 JWT，暂不接入 SSO / 刷新 token / 验证码。
- 后端接口地址与 Swagger 在首版由后端自己提供（springdoc），前端通过 Vite 代理 `/api` 联调。
- 本地开发依赖使用独立 Docker Compose 的 MySQL 8.4，**与宿主机本地 3306 MySQL 及其他项目完全隔离**。
- 首版不引入 Redis、不建角色权限表与菜单表；`sys_user.role_code` 预留角色字段，后续按需迁移扩展。
- 明确不做 Mock 数据，本地联调使用 dev 环境种子测试账号。

## 2. 总体架构

### 2.1 架构形态

采用**单体应用 + 按业务域分包**（模块化单体），不拆 Maven 多模块或微服务，保持首版简单，边界清晰后再演进。

```
education-web (前端 monorepo，独立仓库)
        │  /api  HTTP + Authorization: Bearer <token>
        ▼
education-server (Spring Boot 3.5 单体服务，端口 8080)
        │
        ├─ Spring Security 6（无状态 JWT 过滤链）
        ├─ AuthController / AuthService
        ├─ SysUserMapper（MyBatis-Plus）
        ▼
education-mysql（Docker 容器，127.0.0.1:13306，独立卷/网络）
```

### 2.2 仓库结构

```
education-server/
├─ pom.xml
├─ mvnw / mvnw.cmd               Maven Wrapper（Maven 3.9.9）
├─ .mvn/wrapper/                 Wrapper 配置
├─ docker-compose.yml            隔离的本地 MySQL
├─ doc/                          项目文档
├─ README.md                     启动说明与接口速查
└─ src/
   ├─ main/
   │  ├─ java/com/education/
   │  │  ├─ EducationApplication.java
   │  │  ├─ common/               Result / ErrorCode / BusinessException / GlobalExceptionHandler
   │  │  ├─ config/               SecurityConfig / OpenApiConfig
   │  │  ├─ security/             JwtTokenProvider / JwtAuthenticationFilter / LoginUser
   │  │  │                        RestAuthenticationEntryPoint / RestAccessDeniedHandler
   │  │  ├─ auth/                 AuthController / AuthService / dto
   │  │  └─ user/                 entity/SysUser、mapper/SysUserMapper
   │  └─ resources/
   │     ├─ application.yml       公共配置（端口、JWT、CORS、Flyway、MyBatis-Plus）
   │     ├─ application-dev.yml   dev 数据源（127.0.0.1:13306）与 seed 目录
   │     ├─ application-prod.yml  生产数据源环境变量、关闭 Swagger
   │     └─ db/
   │        ├─ migration/V1__初始化用户表.sql
   │        └─ seed/V2__初始化开发测试账号.sql
   └─ (首版未包含单元测试)
```

### 2.3 分层与职责

| 包 | 职责 | 说明 |
|---|---|---|
| `common` | 统一响应、错误码、业务异常、全局异常处理 | 不依赖 Web 业务模块 |
| `config` | Security 过滤链、CORS、OpenAPI | 集中配置 |
| `security` | JWT 签发解析、认证过滤器、登录用户上下文、401/403 JSON 处理器 | 框架安全基础设施 |
| `auth` | 登录/退出/当前用户接口与业务 | 依赖 security、user |
| `user` | 用户实体与 Mapper | MyBatis-Plus BaseMapper |

## 3. 技术选型

| 类别 | 选型 | 说明 |
|---|---|---|
| 运行环境 | JDK 17 | 本机 OpenJDK 17.0.20 |
| 构建 | Maven Wrapper（Maven 3.9.9） | 不依赖本机旧版 Maven 3.6.3 |
| 框架 | Spring Boot 3.5.16 | Web、Security、Validation |
| 持久层 | MyBatis-Plus 3.5.19（Spring Boot 3 starter） | 注解式实体映射，`@Mapper` 接口 + `BaseMapper` |
| 数据库 | MySQL 8.4（Docker） | 独立隔离实例 |
| 数据库迁移 | Flyway（`flyway-core` + `flyway-mysql`） | 迁移脚本版本化管理 |
| 认证 | Spring Security 6 + JJWT 0.12.7 | 无状态 `STATELESS`，显式 HS256 签名 |
| 接口文档 | springdoc-openapi 2.10.2 | Swagger UI + OpenAPI JSON |
| 其他 | Lombok、Bean Validation | 减少样板代码与参数校验 |

## 4. 本地开发依赖与环境隔离

### 4.1 Docker Compose 设计

`docker-compose.yml`：

- Compose 项目名：`education-server-local`
- 容器名：`education-mysql`
- 镜像：`mysql:8.4`
- 端口映射：`127.0.0.1:13306:3306`（仅本机回环，避开宿主机 3306）
- 独立数据卷：`education_mysql_data`
- 独立网络：`education_network`
- 数据库：`education`，账号：`education / education_local`（均可通过环境变量覆盖）
- healthcheck：`mysqladmin ping`，间隔 5s，超时 3s，重试 20 次

隔离保证：不连接宿主机本地 MySQL，不复用其他 Docker 项目的卷或网络，不使用 `network_mode: host` 或 external volume，数据目录从空开始初始化。

### 4.2 环境 Profile

| 文件 | 关键配置 |
|---|---|
| `application.yml` | 端口 8080；`spring.profiles.active=dev`；Jackson 时区 Asia/Shanghai；Flyway 默认 `classpath:db/migration`；MyBatis-Plus 下划线转驼峰、自增主键；`app.jwt`（issuer/secret/expire-seconds）；`app.cors.allowed-origins`；springdoc Swagger 路径 |
| `application-dev.yml` | 数据源 `jdbc:mysql://127.0.0.1:13306/education?...`；Flyway 额外加载 `classpath:db/seed` |
| `application-prod.yml` | 数据源全部走 `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` 环境变量；Flyway 仅加载 `classpath:db/migration`；关闭 `springdoc` API 文档与 Swagger UI |

环境变量：

| 变量 | 说明 | 默认值（dev） |
|---|---|---|
| `JWT_SECRET` | JWT 签名密钥，至少 32 字节 | 本地默认密钥（仅开发） |
| `JWT_EXPIRE_SECONDS` | token 有效期（秒） | `604800`（7 天） |
| `CORS_ALLOWED_ORIGINS` | 允许的前端来源，逗号分隔 | `http://localhost:5173,http://localhost:5174,http://localhost:5175` |
| `MYSQL_USER` / `MYSQL_PASSWORD` | 开发库账号密码 | `education` / `education_local` |
| `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | 生产数据源 | 无，必须提供 |

## 5. 数据库设计

### 5.1 迁移脚本策略

- `db/migration`：只放结构与正式数据迁移，生产与开发都执行；
- `db/seed`：只放本地联调测试账号，仅 dev profile 加载；
- 文件名使用中文描述（如 `V1__初始化用户表.sql`），版本按 V 序号递增；
- 建表约束：禁止外键、字段名不使用数据库保留字（角色字段命名为 `role_code`）、使用 utf8mb4，表与字段均带注释。

### 5.2 用户表 `sys_user`

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| `id` | BIGINT UNSIGNED | 主键，自增 | 用户 ID |
| `username` | VARCHAR(64) | NOT NULL，唯一索引 `uk_sys_user_username` | 登录账号 |
| `password` | VARCHAR(100) | NOT NULL | BCrypt 加密密码 |
| `name` | VARCHAR(64) | NOT NULL | 用户姓名 |
| `avatar` | VARCHAR(500) | 可空 | 头像地址 |
| `role_code` | VARCHAR(32) | NOT NULL | `ADMIN`-管理员（家长）、`STUDENT`-学生 |
| `status` | TINYINT | NOT NULL，默认 1 | 1-启用，0-禁用 |
| `created_at` | DATETIME | NOT NULL，默认当前时间 | 创建时间 |
| `updated_at` | DATETIME | NOT NULL，默认当前时间，更新时自动刷新 | 更新时间 |

### 5.3 开发测试账号（仅 dev seed）

| 角色 | 账号 | 密码 | 说明 |
|---|---|---|---|
| ADMIN | `admin` | `123456` | 管理员（家长端） |
| STUDENT | `student` | `123456` | 学生端 |

密码使用 BCrypt（`$2a$` 前缀）存储；生产环境不加载 seed 脚本。

## 6. 认证与安全架构

### 6.1 JWT 设计（`JwtTokenProvider`）

- 算法：**HS256**（显式指定 `Jwts.SIG.HS256`）
- 构造时校验：密钥不少于 32 字节、有效期大于 0 秒，不满足抛出 `IllegalArgumentException`
- 签发声明：
  - `iss`：`education-server`（配置项 `app.jwt.issuer`）
  - `sub`：用户 ID 字符串
  - `username`：登录账号
  - `role`：角色编码
  - `iat` / `exp`：签发与过期时间
- 解析：`parseToken` 校验签名、签发者与过期时间，还原 `LoginUser(id, username, roles)`；非法/过期抛出 `JwtException` / `IllegalArgumentException` 由过滤器捕获

### 6.2 认证过滤链

1. `JwtAuthenticationFilter` 读取 `Authorization: Bearer <token>`；
2. 解析成功则构造 `UsernamePasswordAuthenticationToken`（principal 为 `LoginUser`，权限为 `ROLE_<角色>`）写入 `SecurityContext`；
3. token 缺失或非法时不中断过滤链，清空上下文后继续，受保护接口由 `RestAuthenticationEntryPoint` 返回 401 JSON；
4. 其他安全配置：
   - CSRF 关闭、表单登录关闭、无状态会话（`SessionCreationPolicy.STATELESS`）
   - CORS 允许前端三端本地地址、允许凭证、预检缓存 3600s
   - 放行路径：`OPTIONS /**`、`/api/auth/login`、`/error`、`/v3/api-docs/**`、`/swagger-ui/**`、`/swagger-ui.html`
   - 其余路径一律需要认证
   - 已认证但无权限由 `RestAccessDeniedHandler` 返回 403 JSON
   - 排除 `UserDetailsServiceAutoConfiguration`，不生成默认内存用户
   - `@EnableMethodSecurity` 已开启，后续接口可直接使用 `@PreAuthorize`
   - 密码编码器：`BCryptPasswordEncoder`

### 6.3 登录流程

```
POST /api/auth/login
  └─ AuthController.login(@Valid LoginRequest)
       └─ AuthService.login
            ├─ 按 username 查询 sys_user
            ├─ 校验：用户存在 && status == 1 && BCrypt 密码匹配
            │    └─ 任一失败 → BusinessException(LOGIN_FAILED, 1001, "账号或密码错误")
            ├─ jwtTokenProvider.generateToken(id, username, roleCode)
            └─ 返回 LoginResponse(token, UserInfoResponse)
```

- 为不暴露账号是否存在，账号不存在、禁用、密码错误统一文案「账号或密码错误」；
- 登录接口本身在鉴权前调用，不需要 token。

### 6.4 当前用户查询

`GET /api/auth/me` 通过 `@AuthenticationPrincipal LoginUser` 获取登录用户 ID，再查库返回最新用户信息；用户已被删除时抛出 `BusinessException(UNAUTHORIZED)`。

### 6.5 退出登录

`POST /api/auth/logout` 为无状态设计，服务端直接返回成功；JWT 未做服务端吊销，由前端清除本地 token 完成退出。后续如需服务端失效可引入 Redis 黑名单。

## 7. 接口设计

### 7.1 统一响应

```json
{ "code": 0, "data": {}, "message": "success" }
```

- `code = 0` 表示成功；
- 业务失败采用 HTTP 200 + 非 0 `code`（如登录失败 `1001`），与前端 `@education/request` 的 `isSuccess` 约定一致；
- 参数校验失败返回 HTTP 400 + `code = 400`；
- 未认证返回 HTTP 401 JSON；无权限返回 HTTP 403 JSON；
- 未预期异常返回 HTTP 500 + `code = 500`，服务端记录 error 日志，不向客户端泄露异常细节。

### 7.2 错误码

| code | HTTP 状态 | 文案 | 场景 |
|---|---|---|---|
| 0 | 200 | success | 成功 |
| 400 | 200 / 400 | 请求参数错误 / 字段校验文案 | 参数校验、请求体解析失败 |
| 401 | 401 | 未登录或登录已过期 | 缺少/非法/过期 token |
| 403 | 403 | 无权限访问 | 已认证但无权限 |
| 1001 | 200 | 账号或密码错误 | 登录失败（账号不存在/密码错误/账号禁用） |
| 500 | 500 | 系统异常，请稍后重试 | 未预期异常 |

### 7.3 接口列表

| 方法 | 路径 | 鉴权 | 入参 | 返回 |
|---|---|---|---|---|
| POST | `/api/auth/login` | 否 | `{ "username": "admin", "password": "123456" }` | `{ code, data: { token, user: { id, name, avatar, roles } }, message }` |
| POST | `/api/auth/logout` | 是 | 无 | `{ code: 0, data: null, message: "success" }` |
| GET | `/api/auth/me` | 是 | 无 | `{ code, data: { id, name, avatar, roles }, message }` |

登录成功示例：

```json
{
  "code": 0,
  "data": {
    "token": "eyJhbGciOiJIUzI1NiJ9...",
    "user": {
      "id": 1,
      "name": "管理员",
      "avatar": null,
      "roles": ["ADMIN"]
    }
  },
  "message": "success"
}
```

- 认证请求头：`Authorization: Bearer <token>`
- `UserInfoResponse.from(SysUser)` 将单个 `roleCode` 映射为 `roles` 数组，匹配前端用户结构；
- 接口文档（dev）：Swagger UI `http://localhost:8080/swagger-ui.html`，OpenAPI JSON `http://localhost:8080/v3/api-docs`，文档中已配置 `bearerAuth` 安全方案。

## 8. 异常处理设计

- `BusinessException`：可预期业务异常，携带 `code` 与用户可见文案；
- `GlobalExceptionHandler`：
  - `BusinessException` → HTTP 200 + `Result.failure(code, message)`
  - `MethodArgumentNotValidException` → 取第一条字段错误文案，HTTP 400 + `code = 400`
  - `HttpMessageNotReadableException` → HTTP 400 +「请求参数错误」
  - `Exception` → 记录 error 日志，HTTP 500 +「系统异常，请稍后重试」
- 安全层 401 / 403 由 `RestAuthenticationEntryPoint` / `RestAccessDeniedHandler` 直接写 JSON，与统一响应结构保持一致。

## 9. 工程规范

- 遵循后端开发规范：方法级注释与实现保持一致；SQL 与文档使用中文命名；异常与错误码集中管理；
- 依赖注入统一使用构造器注入（`@RequiredArgsConstructor` 或显式构造）；
- 接口返回 DTO（`record`），不直接暴露实体；
- 提交前确认开发分支，未明确要求不自动提交；
- 首版未保留单元测试文件，功能验证通过构建、启动与接口实测完成；后续可按需补充测试。

## 10. 与前端联调

- 开发代理：`education-web` 三端 `.env.development` 设置 `VITE_PROXY_TARGET=http://localhost:8080`，前端请求 `/api/**` 由 Vite 代理到后端，避免跨域；
- 后端同时配置 CORS 允许 `http://localhost:5173`、`5174`、`5175`，直连也可用；
- 前端登录态：登录成功后保存 token 到各自前缀的 storage；401 时前端自动清登录态并回登录页；
- 后续后端接口若使用 OpenAPI，可在前端 `packages/api` 通过 orval 生成类型与函数。

## 11. 当前状态与已知限制

### 11.1 已验证

- `./mvnw clean verify`：BUILD SUCCESS（首版无测试用例）；
- `docker compose up -d`：`education-mysql` 启动并 healthy，端口 13306；
- 启动后 Flyway 成功执行 2 个迁移，`education` 库建表并写入开发测试账号；
- 接口实测：admin/student 登录成功，`/api/auth/me` 返回正确角色；错误密码返回 `1001`；无 token / 非法 token 返回 HTTP 401 JSON；参数校验返回 HTTP 400；CORS 预检通过；
- 通过前端 Vite 5173 / 5175 代理登录成功。

### 11.2 已知限制与后续方向

- **首版仅登录基座**：学生、家长（管理员）、课程等业务域尚未建设；
- **无 RBAC 角色权限表 / 菜单表**：当前仅 `sys_user.role_code` 与 JWT 中角色声明，后续需求明确后通过 Flyway 迁移新增；
- **无 Redis**：验证码、token 吊销黑名单、缓存等按需引入；
- **JWT 无刷新机制**：有效期默认 7 天，过期后需重新登录；
- **Flyway 版本提示**：当前 Spring Boot 管理的 Flyway 对 MySQL 8.4 提示“尚未测试”警告，迁移功能正常，后续升级 Flyway 可消除；
- **未包含**：单元测试与集成测试代码、Maven 多模块拆分、微服务/网关/注册中心、CI 流水线、Docker 镜像构建、错误监控。

## 12. 关键设计决策记录

| 决策 | 选择 | 理由 |
|---|---|---|
| 仓库形态 | 与前端分开的独立仓库 | 语言工具链、发布节奏、权限边界不同；通过 OpenAPI / 接口约定协作 |
| 架构形态 | 单应用按业务域分包 | 首版需求简单，避免过早多模块/微服务化，边界清晰后再拆 |
| ORM | MyBatis-Plus | CRUD 高效，复杂 SQL 可控，符合团队技术栈 |
| 鉴权 | Spring Security 6 + JWT 无状态 | 标准、可控，便于后续扩展方法级权限与接口角色校验 |
| 本地数据库 | 独立 Docker Compose MySQL（13306） | 与本地 MySQL 和其他项目彻底隔离，独立卷/网络/端口/账号 |
| 种子数据 | 独立 `db/seed` 目录仅 dev 加载 | 防止测试账号进入生产环境 |
| 密码存储 | BCrypt | 行业标准，避免明文与可逆加密 |
| 错误响应 | 统一 `{ code, data, message }` | 与前端请求层约定一致，业务失败与 HTTP 状态分离 |
| 角色设计 | ADMIN（家长/管理员）与 STUDENT | 家长即管理员，不单独设 PARENT 角色；学生 PC/H5 共用 STUDENT |
