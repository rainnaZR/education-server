# education-server 架构设计文档

> 文档位置：`doc/education-server架构设计文档.md`
> 对应仓库：`education-server`（后端独立仓库）
> 技术栈基线：Java 17 + Spring Boot 3.5.16 + MyBatis-Plus 3.5.19

## 1. 项目概述

### 1.1 业务定位

education-server 是教育项目的后端服务，与前端仓库 `education-web` 独立开发、独立部署，通过 `/api` 接口约定联调。

- 管理端（家长端）：使用 `ADMIN` 角色登录，维护 9 学科平铺的单元与英语单词，后续扩展知识点/题目与学情报告；
- 学生端：PC 端与 H5 端共用 `STUDENT` 角色，按学科查看单元、学习英语单词、记忆卡自评与听音写词；
- 当前范围（v0.1）：账号密码登录、JWT 鉴权与角色路径隔离（`/api/admin/**` 仅 ADMIN、`/api/student/**` 仅 STUDENT）、单元 CRUD（9 学科平铺、按学科/学期/标题筛选）、英语单词 CRUD/模板下载/Excel 导入、学生端单元与单词学习记录（掌握度/自评/听写）。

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
        ├─ Spring Security 6（无状态 JWT 过滤链 + 路径角色规则）
        ├─ auth/          AuthController / AuthService（登录 / 退出 / 当前用户）
        ├─ study/         StudyUnit / Vocabulary / VocabularyLearning 业务与接口
        ├─ user/          SysUserMapper（MyBatis-Plus）
        │                 （英语单词 Excel 导入基于 Apache POI）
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
   │  │  ├─ user/                 entity/SysUser、mapper/SysUserMapper
   │  │  └─ study/                entity / mapper / dto / service / controller（单元、单词、学习记录）
   │  │     ├─ controller/        AdminUnitController / AdminVocabularyController / StudentStudyController
   │  │     ├─ service/           StudyUnitService / VocabularyService / VocabularyLearningService
   │  │     └─ entity/            StudyUnit / Vocabulary / VocabularyLearning
   │  └─ resources/
   │     ├─ application.yml       公共配置（端口、JWT、CORS、Flyway、multipart 5MB、MyBatis-Plus）
   │     ├─ application-dev.yml   dev 数据源（127.0.0.1:13306）与 seed 目录
   │     ├─ application-prod.yml  生产数据源环境变量、关闭 Swagger
   │     └─ db/
   │        ├─ migration/V1__初始化用户表.sql
   │        ├─ migration/V3__新增学习单元单词与学习记录表.sql
   │        └─ seed/V2__初始化开发测试账号.sql
   └─ (当前无单元测试文件)
```

### 2.3 分层与职责

| 包 | 职责 | 说明 |
|---|---|---|
| `common` | 统一响应、错误码、业务异常、全局异常处理 | 不依赖 Web 业务模块 |
| `config` | Security 过滤链、CORS、OpenAPI | 集中配置 |
| `security` | JWT 签发解析、认证过滤器、登录用户上下文、401/403 JSON 处理器 | 框架安全基础设施 |
| `auth` | 登录/退出/当前用户接口与业务 | 依赖 security、user |
| `user` | 用户实体与 Mapper | MyBatis-Plus BaseMapper |
| `study` | 学科平铺的单元、单词、学习记录；Excel 导入 | 依赖 user（学生身份取 JWT 用户 ID）；不依赖角色权限表 |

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
| 接口文档 | springdoc-openapi 2.10.2 | Swagger UI + OpenAPI JSON（含 bearerAuth） |
| Excel 导入导出 | Apache POI 5.5.1（`poi-ooxml`） | 单词 `.xlsx` 模板下载与批量导入解析 |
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

### 5.4 学习单元表 `study_unit`

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| `id` | BIGINT UNSIGNED | 主键，自增 | 单元 ID |
| `subject` | VARCHAR(32) | NOT NULL，联合唯一 | 学科（9 科平铺：语文/数学/英语/物理/化学/生物/历史/地理/道德与法治） |
| `textbook_version` | VARCHAR(64) | NOT NULL，联合唯一 | 教材版本（如人教版） |
| `semester` | VARCHAR(32) | NOT NULL，联合唯一，普通索引 | 学期（如八年级上册） |
| `unit_no` | INT | NOT NULL，联合唯一 | 单元序号 |
| `title` | VARCHAR(128) | NOT NULL | 单元标题 |
| `is_current` | TINYINT | NOT NULL，默认 0 | 是否当前学习单元：1/0；同范围设为当前时自动取消其他单元 |
| `sort_order` | INT | NOT NULL，默认 0 | 排序值，越小越靠前 |
| `status` | TINYINT | NOT NULL，默认 1 | 1-启用，0-停用（学生端只返回启用） |
| `created_at` / `updated_at` | DATETIME | 默认当前时间 / 自动刷新 | 时间戳 |

唯一约束 `uk_study_unit_no (subject, textbook_version, semester, unit_no)`；存在关联单词时禁止删除。

### 5.5 单词表 `vocabulary`

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| `id` | BIGINT UNSIGNED | 主键，自增 | 单词 ID |
| `unit_id` | BIGINT UNSIGNED | NOT NULL，联合唯一/索引 | 所属单元 ID |
| `word` | VARCHAR(128) | NOT NULL，联合唯一 | 单词/短语 |
| `phonetic` | VARCHAR(128) | 可空 | 音标 |
| `part_of_speech` | VARCHAR(32) | 可空 | 词性 |
| `meaning` | VARCHAR(500) | NOT NULL | 释义 |
| `example` | VARCHAR(1000) | 可空 | 例句 |
| `collocation` | VARCHAR(500) | 可空 | 固定搭配 |
| `difficulty` | VARCHAR(16) | NOT NULL，默认 `BASIC` | 难度：BASIC-基础，IMPROVE-提高，TRICKY-易错 |
| `audio_url` | VARCHAR(500) | 可空 | 发音音频地址；为空时前端用浏览器 speechSynthesis 兜底 |
| `sort_order` | INT | NOT NULL，默认 0 | 排序值 |
| `created_at` / `updated_at` | DATETIME | 默认当前时间 / 自动刷新 | 时间戳 |

唯一约束 `uk_vocabulary_unit_word (unit_id, word)`；删除单词时同步删除其学习记录。

### 5.6 学生单词学习记录表 `vocabulary_learning`

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| `id` | BIGINT UNSIGNED | 主键，自增 | 记录 ID |
| `student_id` | BIGINT UNSIGNED | NOT NULL，联合唯一/索引 | 学生用户 ID（来自 JWT） |
| `vocabulary_id` | BIGINT UNSIGNED | NOT NULL，联合唯一/索引 | 单词 ID |
| `mastery` | TINYINT | NOT NULL，默认 0 | 掌握度：0-未学，1-认识，2-会拼，3-会用 |
| `card_status` | VARCHAR(16) | 可空 | 最近记忆卡自评：KNOWN/FUZZY/UNKNOWN |
| `dictation_correct_count` | INT | NOT NULL，默认 0 | 听写正确次数 |
| `dictation_wrong_count` | INT | NOT NULL，默认 0 | 听写错误次数 |
| `last_study_at` | DATETIME | 可空 | 最近学习时间 |
| `created_at` / `updated_at` | DATETIME | 默认当前时间 / 自动刷新 | 时间戳 |

唯一约束 `uk_vocabulary_learning_student_vocab (student_id, vocabulary_id)`。掌握度规则：记忆卡自评 KNOWN 时 mastery 至少提升到 1；听写正确时至少提升到 2；当前不做自动降级（后续由复习引擎统一演进）。

### 5.7 迁移策略与无外键约束

- Flyway 迁移已应用至 v3（`V1` 用户表、`V2` 开发种子、`V3` 单元/单词/学习记录）；
- 所有表不建外键，删除保护与级联清理由业务层保证；
- 字段名避免数据库保留字（角色字段使用 `role_code`，状态用 `status` 等非保留字）。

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
   - 角色路径规则：`/api/admin/**` 仅 `ADMIN`（hasRole）、`/api/student/**` 仅 `STUDENT`（hasRole）
   - 其余路径一律需要认证
   - 角色不符由 `RestAccessDeniedHandler` 返回 HTTP 403 JSON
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
| 2001 | 200 | 单元不存在 | 编辑/删除/单词关联单元时单元 ID 不存在 |
| 2002 | 200 | 该学期下单元序号已存在 | 同一学科+教材版本+学期下 unitNo 重复 |
| 2003 | 200 | 该单元下存在单词，请先删除单词 | 删除仍有单词的单元 |
| 2010 | 200 | 单词不存在 | 编辑/删除单词或学生学习提交时 ID 不存在 |
| 2011 | 200 | 该单元下单词已存在 | 同单元新增/编辑重复单词 |
| 2020 | 200 | 导入文件为空 | 上传文件为空、非 `.xlsx` 或文件中无有效数据行 |
| 2021 | 200 | 导入文件格式不正确，请使用模板文件 | 文件无法解析或表头与模板不一致 |
| 500 | 500 | 系统异常，请稍后重试 | 未预期异常 |

批量导入校验失败时不抛异常，返回 `{ successCount: 0, failedCount, errors: [{ row, message }] }`，整批不写入；`row` 为 Excel 行号（含表头）。

### 7.3 接口列表

| 方法 | 路径 | 鉴权 | 入参 | 返回 |
|---|---|---|---|---|
| POST | `/api/auth/login` | 否 | `{ "username": "admin", "password": "123456" }` | `{ code, data: { token, user: { id, name, avatar, roles } }, message }` |
| POST | `/api/auth/logout` | 是 | 无 | `{ code: 0, data: null, message: "success" }` |
| GET | `/api/auth/me` | 是 | 无 | `{ code, data: { id, name, avatar, roles }, message }` |
| GET/POST | `/api/admin/units` | ADMIN | 查询参数 `page,pageSize,subject,semester,keyword`；新增 `{ subject,textbookVersion,semester,unitNo,title,isCurrent,sortOrder,status }` | 分页单元列表 `{ list,total,page,pageSize }` / 新建单元 |
| PUT/DELETE | `/api/admin/units/{id}` | ADMIN | 同上请求体 | 编辑结果 / 删除成功（有单词时拒绝） |
| GET/POST | `/api/admin/vocabularies` | ADMIN | 查询参数 `unitId,keyword,page,pageSize`；新增单词字段 | 分页单词列表 / 新建单词 |
| PUT/DELETE | `/api/admin/vocabularies/{id}` | ADMIN | 单词字段 | 编辑结果 / 删除成功（级联删学习记录） |
| GET | `/api/admin/vocabularies/import-template` | ADMIN | 无 | `.xlsx` 附件（表头：单词/音标/词性/释义/例句/固定搭配/难度/音频地址（可选）） |
| POST | `/api/admin/vocabularies/import` | ADMIN | multipart：`unitId` + `file`（`.xlsx`） | `{ successCount, failedCount, errors }`，有错误行整批不导入 |
| GET | `/api/student/units` | STUDENT | 可空 `subject` | 启用单元列表（含 vocabularyCount / studiedCount / masteredCount） |
| GET | `/api/student/units/{unitId}/vocabularies` | STUDENT | 无 | 单元单词列表（含当前学生 mastery / cardStatus / 听写次数 / lastStudyAt） |
| POST | `/api/student/vocabularies/{id}/card` | STUDENT | `{ cardStatus: KNOWN/FUZZY/UNKNOWN }` | 学习状态 `{ vocabularyId, mastery, cardStatus, dictationCorrectCount, dictationWrongCount, lastStudyAt }` |
| POST | `/api/student/vocabularies/{id}/dictation` | STUDENT | `{ answer }` | `{ correct, correctAnswer, mastery, dictationCorrectCount, dictationWrongCount }` |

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
- 分页响应统一为 `{ list, total, page, pageSize }`，`pageSize` 上限 100；
- 学生端身份（studentId）一律取 JWT 解析的 `LoginUser.id`，接口不接收前端传入的学生 ID；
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
- 当前未保留单元测试文件，功能验证通过构建、启动与接口实测完成；后续可按需补充测试。

## 10. 与前端联调

- 开发代理：`education-web` 三端 `.env.development` 设置 `VITE_PROXY_TARGET=http://localhost:8080`，前端请求 `/api/**` 由 Vite 代理到后端，避免跨域；
- 后端同时配置 CORS 允许 `http://localhost:5173`、`5174`、`5175`，直连也可用；
- 前端登录态：登录成功后保存 token 到各自前缀的 storage；401 时前端自动清登录态并回登录页；
- 后续后端接口若使用 OpenAPI，可在前端 `packages/api` 通过 orval 生成类型与函数。

## 11. 当前状态与已知限制

### 11.1 已验证

- `./mvnw clean verify`：BUILD SUCCESS（当前无测试用例，输出 No tests to run）；
- `docker compose up -d`：`education-mysql` 启动并 healthy，端口 13306；
- 启动后 Flyway 成功执行 3 个迁移（V1 用户表、V2 开发种子、V3 单元/单词/学习记录），`education` 库建表并写入开发测试账号；
- 登录/鉴权实测：admin/student 登录成功，`/api/auth/me` 返回正确角色；错误密码返回 `1001`；无 token / 非法 token 返回 HTTP 401 JSON；参数校验返回 HTTP 400；CORS 预检通过；
- study 业务接口实测：单元新增/重复序号拦截（2002）/分页；单词新增/模板下载/模板导入成功/重复导入返回失败明细且不写入；学生端单元进度统计、记忆卡自评（mastery 0→1）、听音写词错误计数、听音写词正确（mastery 1→2）；
- 角色隔离实测：学生访问 `/api/admin/**` 返回 403，管理员访问 `/api/student/**` 返回 403；通过前端 Vite 5173/5174/5175 代理登录与学习接口均成功。

### 11.2 已知限制与后续方向

- **v0.1 学习模块已落地**：9 学科平铺单元管理、英语单词 CRUD/Excel 导入、学生端单元/单词学习记录（记忆卡、听写）；非英语学科暂无学习内容（仅单元管理与占位）；
- **待实现业务**：账号管理（创建/绑定/启停/改密重置）、家长-学生绑定、知识点/学习内容、题库、练习判分、错题本、复习引擎、每日任务、学情分析/家长报告；
- **无 RBAC 角色权限表 / 菜单表**：当前仅 `sys_user.role_code`、JWT 角色声明与路径级 `hasRole` 校验，后续需求明确后通过 Flyway 迁移新增；
- **无 Redis**：验证码、token 吊销黑名单、缓存等按需引入；退出登录为无状态空操作，仅前端清 token；
- **JWT 无刷新机制**：有效期默认 7 天，过期后需重新登录；
- **测试缺失**：后端单元测试文件已移除，当前无自动化测试；`./mvnw verify` 不执行测试用例；
- **Flyway 版本提示**：当前 Spring Boot 管理的 Flyway 对 MySQL 8.4 提示“尚未测试”警告，迁移功能正常，后续升级 Flyway 可消除；
- **未包含**：Maven 多模块拆分、微服务/网关/注册中心、CI 流水线、Docker 镜像构建、错误监控、Redis/文件存储。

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
| 学科模型 | subject 字符串平铺 9 学科，不做文理分类 | 单元通过 `(subject, textbook_version, semester, unit_no)` 唯一；前端 9 学科常量平铺筛选；后续可升级学科字典 |
| 内容范围 | v0.1 英语单词先行，其他学科仅单元占位 | 先跑通「内容生产 → 英语单词学习」闭环，再按 PRD v0.2 泛化到知识点与第二学科 |
| 单词导入 | Apache POI 解析 `.xlsx`，整批校验、全部通过才写入 | 有错误行返回行号+原因且不写入，避免半成功脏数据 |
| 掌握度规则 | 记忆卡 KNOWN → mastery>=1；听写正确 → mastery>=2；不做自动降级 | 单端先以简单确定性规则落地，复习引擎与加权规则后续统一设计 |
| 学生数据范围 | 学生接口只读取 JWT 中的 userId 作为 studentId | 不信任前端传参，防止越权查看他人学习记录 |
