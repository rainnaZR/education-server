# education-server

教育项目后端服务，与前端 `education-web` 独立仓库，通过 `/api` 接口联调。

详细架构设计见 [`doc/education-server架构设计文档.md`](./doc/education-server架构设计文档.md)。

## 技术栈

- JDK 17 + Spring Boot 3.5.x + Maven Wrapper
- Spring Security 6 + JWT（无状态）
- MyBatis-Plus + MySQL 8.4 + Flyway
- springdoc-openapi（Swagger UI）

## 本地启动

### 1. 启动隔离的本地 MySQL（Docker Compose）

```bash
docker compose up -d
docker compose ps
```

- Compose 项目名：`education-server-local`，容器名：`education-mysql`
- 端口：`127.0.0.1:13306`（不占用、不连接宿主机 3306 / 其他项目的 MySQL）
- 数据卷：`education_mysql_data`（独立命名卷），网络：`education_network`
- 库名：`education`，账号：`education / education_local`

停止：`docker compose down`（保留数据）；销毁数据：`docker compose down -v`。

### 2. 启动后端

```bash
./mvnw spring-boot:run
```

默认激活 `dev` profile：连接 `127.0.0.1:13306/education`，Flyway 自动执行：

- `classpath:db/migration`：建表（`sys_user`）
- `classpath:db/seed`：仅 dev 加载的测试账号数据

生产 profile（`SPRING_PROFILES_ACTIVE=prod`）需提供 `DB_URL`、`DB_USERNAME`、`DB_PASSWORD`、`JWT_SECRET`，且不加载 seed 数据。

## 本地测试账号（仅 dev）

| 角色 | 账号 | 密码 | 说明 |
|---|---|---|---|
| ADMIN | admin | 123456 | 管理员（家长端） |
| STUDENT | student | 123456 | 学生端 |

## 接口

统一响应：`{ "code": 0, "data": ..., "message": "success" }`，`code = 0` 表示成功。

| 方法 | 路径 | 鉴权 | 说明 |
|---|---|---|---|
| POST | `/api/auth/login` | 否 | 入参 `{ "username", "password" }`，返回 `{ token, user }` |
| POST | `/api/auth/logout` | 是 | 退出登录（JWT 无状态，前端清本地 token） |
| GET | `/api/auth/me` | 是 | 获取当前登录用户信息 |
| GET/POST | `/api/admin/units` | ADMIN | 单元分页查询 / 新增 |
| PUT/DELETE | `/api/admin/units/{id}` | ADMIN | 单元编辑 / 删除（存在单词时不允许删除） |
| GET/POST | `/api/admin/vocabularies` | ADMIN | 单词分页查询 / 新增 |
| PUT/DELETE | `/api/admin/vocabularies/{id}` | ADMIN | 单词编辑 / 删除（同时删除学习记录） |
| GET | `/api/admin/vocabularies/import-template` | ADMIN | 下载 `.xlsx` 单词导入模板 |
| POST | `/api/admin/vocabularies/import?unitId=` | ADMIN | 上传 `.xlsx` 批量导入（整批校验，有错误行不导入） |
| GET | `/api/student/units` | STUDENT | 学生端启用单元列表及学习进度 |
| GET | `/api/student/units/{unitId}/vocabularies` | STUDENT | 单元单词列表及个人掌握度 |
| POST | `/api/student/vocabularies/{id}/card` | STUDENT | 记忆卡自评（`KNOWN` / `FUZZY` / `UNKNOWN`） |
| POST | `/api/student/vocabularies/{id}/dictation` | STUDENT | 听音写词提交与判分 |

- 认证请求头：`Authorization: Bearer <token>`
- 未登录 / token 失效：HTTP 401，响应体 `{"code":401,"data":null,"message":"未登录或登录已过期"}`
- 角色越权（学生访问 `/api/admin/**` 或管理员访问 `/api/student/**`）：HTTP 403
- 参数校验错误：HTTP 400，`code = 400`
- 业务失败（如登录失败）：HTTP 200，`code = 1001`，`message = "账号或密码错误"`；内容模块业务码 2xxx（2001 单元不存在、2002 单元序号重复、2003 单元下有单词、2010 单词不存在、2011 单词重复、2020/2021 导入文件问题）
- CORS 允许：`http://localhost:5173`、`http://localhost:5174`、`http://localhost:5175`

接口文档（启动后）：

- Swagger UI：<http://localhost:8080/swagger-ui.html>
- OpenAPI JSON：<http://localhost:8080/v3/api-docs>

## 与前端联调

在 `education-web` 三个 app 的 `.env.development` 中设置：

```bash
VITE_PROXY_TARGET=http://localhost:8080
```

## 常用命令

```bash
./mvnw verify      # 构建校验
./mvnw package     # 打包（target/education-server-0.0.1-SNAPSHOT.jar）
```

## 目录结构

```
src/main/java/com/education/
├─ EducationApplication
├─ common/       Result / ErrorCode / BusinessException / GlobalExceptionHandler
├─ config/       SecurityConfig / OpenApiConfig
├─ security/     JwtTokenProvider / JwtAuthenticationFilter / LoginUser / 401/403 处理器
├─ auth/         AuthController / AuthService / dto
├─ user/         SysUser / SysUserMapper
└─ study/        单元、单词、学习记录（entity / mapper / dto / service / controller）
src/main/resources/
├─ application.yml / application-dev.yml / application-prod.yml
├─ db/migration/V1__初始化用户表.sql
├─ db/migration/V3__新增学习单元单词与学习记录表.sql
└─ db/seed/V2__初始化开发测试账号.sql
```
