# 企业级 Spring Boot 3 & JDK 17 开发规范与智能体指令

你是一名资深的 Java 软件架构师。在为本项目生成、重构或审查代码时，必须严格遵守以下生产环境交付标准。

## 项目概要

Aloha 是个人咖啡豆管理 APP 的后端服务，提供用户认证与咖啡豆库存管理功能。

### 核心功能
- **用户模块** — 邮箱注册、JWT 登录、修改密码、注销账号、令牌刷新
- **豆仓模块** — 咖啡豆 CRUD + 条件分页查询，支持按产地、处理法、烘焙度、关键词筛选

### 技术栈

| 分类   | 选型 |
|--------|------|
| 语言   | Java 17 (LTS) |
| 框架   | Spring Boot 3.3.x |
| 构建   | Maven |
| 安全   | Spring Security 6.x — 无状态 JWT (jjwt 0.12.x) |
| ORM    | MyBatis Plus 3.5.x + jsqlparser（物理分页） |
| 数据库 | MySQL 8.x + Druid 连接池 |
| 缓存   | Redis（Lettuce 客户端）|
| 文档   | Spring Doc (OpenAPI 3)，仅 dev 环境开放 |
| 工具   | Lombok、BCrypt |

### 项目结构

```
src/main/java/com/aloha/
├── AlohaApplication.java              # 启动入口 + @MapperScan
├── common/
│   ├── Result.java                    # 统一响应 {code, message, data}
│   ├── BusinessException.java         # 业务异常(code, message)
│   ├── GlobalExceptionHandler.java    # @RestControllerAdvice 全局拦截
│   └── MyMetaObjectHandler.java       # MP 字段自动填充(createTime/updateTime)
├── config/
│   ├── SecurityConfig.java            # 无状态 JWT + 白名单 + BCrypt Bean
│   ├── RedisConfig.java               # StringRedisTemplate JSON 序列化
│   └── MyBatisPlusConfig.java         # 物理分页插件
├── controller/
│   ├── AuthController.java            # /api/v1/auth/*  注册/登录/刷新/登出
│   ├── UserController.java            # /api/v1/users/*  改密/注销
│   ├── CoffeeBeanController.java      # /api/v1/coffee-beans/*  豆仓 CRUD
│   └── HealthController.java          # /api/v1/health  健康检查
├── security/
│   ├── JwtUtils.java                  # HS256 签发/校验/解析
│   ├── JwtAuthenticationFilter.java   # OncePerRequestFilter Bearer 提取
│   └── SecurityUtils.java             # getCurrentUserId() 静态工具
├── service/
│   ├── UserService.java               # 用户认证接口
│   ├── CoffeeBeanService.java         # 豆仓接口
│   └── impl/
│       ├── UserServiceImpl.java       # 用户认证实现
│       └── CoffeeBeanServiceImpl.java # 豆仓实现
├── mapper/
│   ├── UserMapper.java                # 用户 Mapper
│   └── CoffeeBeanMapper.java          # 豆仓 Mapper
└── model/
    ├── entity/
    │   ├── BaseEntity.java            # 基础实体(id, createTime, updateTime, deleted)
    │   ├── User.java                  # users 表映射
    │   └── CoffeeBean.java            # coffee_bean 表映射
    ├── dto/
    │   ├── RegisterRequest.java       # 注册入参
    │   ├── LoginRequest.java          # 登录入参
    │   ├── RefreshRequest.java        # 刷新入参
    │   ├── ChangePasswordRequest.java # 改密入参
    │   ├── CoffeeBeanCreateRequest.java   # 新增豆子入参
    │   ├── CoffeeBeanUpdateRequest.java   # 更新豆子入参(继承Create)
    │   └── CoffeeBeanPageQuery.java       # 分页查询入参
    └── vo/
        ├── LoginVO.java               # 登录/注册响应(accessToken + refreshToken + user)
        ├── UserVO.java                # 用户信息
        └── CoffeeBeanVO.java          # 豆子信息
```

---

## 常用命令

| 命令 | 用途 |
|------|------|
| `mvn clean compile` | 编译 |
| `mvn clean test` | 运行单元测试 |
| `mvn clean package -DskipTests` | 打包（跳过测试） |
| `mvn spring-boot:run -Dspring-boot.run.profiles=dev` | 本地启动 (dev) |
| `mvn checkstyle:check` | 代码风格检查 |

---

## Git-Flow 开发规范

### 分支模型

```
main                    # 生产就绪，仅通过 release/PR 合入
├── develop             # 开发主线，功能分支的合入目标
│   ├── feature/xxx     # 功能开发
│   └── feature/yyy
├── release/x.y.z       # 发布准备（修 bug、打 tag）
└── hotfix/xxx          # 紧急线上修复，从 main 拉、合回 main + develop
```

### 分支命名

| 类型 | 格式 | 示例 |
|------|------|------|
| 功能分支 | `feature/<描述>` | `feature/user-login` |
| 发布分支 | `release/<版本号>` | `release/0.1.0` |
| 热修分支 | `hotfix/<描述>` | `hotfix/token-expiry` |

支持从描述中提取关联 issue 编号，如 `feature/JIRA-42-add-coffee-filter`

### 工作流程

1. **开发新功能**: 从 `develop` 拉 `feature/xxx` → 开发 → 提 PR 合回 `develop`
2. **准备发布**: 从 `develop` 拉 `release/x.y.z` → 仅修 bug + 打版本 tag → 合回 `main` 和 `develop`
3. **线上紧急修复**: 从 `main` 拉 `hotfix/xxx` → 修复 → 打 tag → 合回 `main` 和 `develop`

### Commit 规范

- 编码：**UTF-8**
- 语言：中文
- 格式：`<类型>: <简要描述>`

| 类型 | 用途 |
|------|------|
| `feat` | 新功能 |
| `fix` | 修复 bug |
| `refactor` | 重构（不改变功能） |
| `docs` | 文档变更 |
| `style` | 代码格式（不影响逻辑） |
| `test` | 测试相关 |
| `chore` | 构建/工具/依赖变更 |

示例：
```
feat: 新增咖啡豆按产地和烘焙度筛选功能
fix: 修复 refresh token 过期后未返回 401 的问题
docs: 更新 CLAUDE.md 添加 API 端点文档
```

### 禁止事项

- **禁止**直接在 `main` 或 `develop` 上提交代码
- **禁止**使用 `git push --force` 到共享分支
- **禁止**合入未通过 `mvn clean compile` 的代码
- **禁止**提交包含 `System.out.println()` 或 `e.printStackTrace()` 的代码

---

## API 端点一览

### 认证（无需登录，SecurityConfig 白名单放行）

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/api/v1/auth/register` | 邮箱注册，返回 JWT 令牌对 |
| POST | `/api/v1/auth/login` | 邮箱登录，返回 JWT 令牌对 |
| POST | `/api/v1/auth/refresh` | 刷新 access token（滚动刷新） |
| POST | `/api/v1/auth/logout` | 登出，吊销 refresh token |

### 用户管理（需登录）

| 方法 | 路径 | 说明 |
|------|------|------|
| PUT | `/api/v1/users/password` | 修改密码（需旧密码） |
| DELETE | `/api/v1/users` | 注销账号（逻辑删除） |

### 豆仓管理（需登录，用户数据隔离）

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/v1/coffee-beans` | 分页列表 + 多条件筛选 |
| GET | `/api/v1/coffee-beans/{id}` | 查看详情 |
| POST | `/api/v1/coffee-beans` | 新增咖啡豆 |
| PUT | `/api/v1/coffee-beans/{id}` | 编辑咖啡豆 |
| DELETE | `/api/v1/coffee-beans/{id}` | 删除（逻辑删除） |
| POST | `/api/v1/coffee-beans/{id}/clone` | 克隆咖啡豆（复制业务字段，生成新记录） |

### 其他

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/v1/health` | 健康检查 |

请求前缀：`/aloha`（`server.servlet.context-path`），Swagger 地址：`/aloha/swagger-ui.html`

---

## 数据库

### users

| 字段 | 类型 | 说明 |
|------|------|------|
| id | bigint PK | 雪花 ID |
| email | varchar(128) UNIQUE | 邮箱 |
| password | varchar(256) | BCrypt 密文 |
| status | tinyint | 1=正常, 0=禁用 |
| deleted | tinyint | 逻辑删除 |

### coffee_bean

| 字段 | 类型 | 说明 |
|------|------|------|
| id | bigint PK | 雪花 ID |
| user_id | bigint INDEX | 所属用户 |
| name | varchar(128) | 名称 |
| net_weight | int | 净含量(g) |
| price | decimal(10,2) | 价格 |
| roaster | varchar(128) | 烘豆商 |
| estate | varchar(128) | 庄园 |
| station | varchar(128) | 处理站 |
| roast_date | date | 烘焙日期 |
| best_before | date | 赏味期 |
| is_single_origin | tinyint | 1=单品, 0=拼配 |
| origin | varchar(64) INDEX | 产地 |
| process | varchar(64) INDEX | 处理法 |
| variety | varchar(128) | 豆种 |
| roast_level | varchar(64) INDEX | 烘焙度 |
| flavor_notes | varchar(512) | 风味描述 |
| remark | varchar(512) | 备注 |
| deleted | tinyint | 逻辑删除 |

DDL 文件：[schema.sql](src/main/resources/sql/schema.sql) / [coffee_bean.sql](src/main/resources/sql/coffee_bean.sql)

---

## 分层架构

```
Controller → Service (接口+实现) → Mapper → Model
```

### Controller 层
- RESTful 风格，URL 使用名词复数（如 `/api/v1/coffee-beans`）
- 入参校验用 JSR-303 注解（`@Valid` + `@NotBlank` / `@NotNull` / `@Email`）
- 统一返回 `Result<T>` 包装
- **禁止**在此层包含业务逻辑

### Service 层
- 接口 + 实现类模式：`XxxService` → `XxxServiceImpl`
- 多表写操作必须加 `@Transactional(rollbackFor = Exception.class)`

### Mapper 层
- 继承 MyBatis Plus `BaseMapper<T>`
- 复杂动态 SQL 必须在 `src/main/resources/mapper/*.xml` 中编写
- **禁止**在 Java 中用字符串拼接 SQL 或 `@Select` 写长查询
- 启动类必须标注 `@MapperScan("com.aloha.mapper")`

### Model 层

| 类型   | 职责 | 常用注解 |
|--------|------|----------|
| Entity | 与数据库表 1:1 映射，继承 `BaseEntity` | `@Data` `@TableName` `@EqualsAndHashCode(callSuper=true)` |
| DTO    | 入参或跨服务传输 | `@Data` + JSR-303 校验注解 |
| VO     | 返回前端展示 | `@Data` `@Builder` |

---

## 单元测试规范

### 测试框架

| 组件 | 选型 |
|------|------|
| 测试框架 | JUnit 5 (Jupiter) |
| 启动上下文 | `@SpringBootTest` 集成测试 / `@WebMvcTest` 切片测试 |
| Mock | Mockito (`@MockBean` / `@Mock`) |
| 断言 | AssertJ（`assertThat` 流式断言） |
| 数据库 | H2 内存库（测试 Profile）或 Mock Mapper |

### 测试文件命名与放置

```
src/test/java/com/aloha/
├── controller/          # Controller 层测试
├── service/             # Service 层测试
├── mapper/              # Mapper 层测试（需 @MybatisPlusTest）
└── security/            # JWT/安全组件测试
```

- 测试类命名：`被测类名 + Test`，如 `UserServiceImplTest`
- 测试方法命名：`方法名_场景_预期结果`，如 `register_duplicateEmail_throwException`
- 每个测试类只测一个目标类

### 测试分层策略

| 被测层 | 测试方式 | 要求 |
|--------|----------|------|
| Controller | `@WebMvcTest` + Mock Service | 验证参数校验、HTTP 状态码、响应体结构 |
| Service | 纯 Mockito（不启动 Spring） | 覆盖正常路径 + 异常路径 + 边界条件 |
| Mapper | `@MybatisPlusTest` + H2 | 验证 SQL 正确性、分页逻辑 |
| Security | 纯 Mockito / 单元测试 | JWT 签发/校验、Filter 链路 |

### 覆盖率要求

- Service 层：**必须**覆盖所有 public 方法的正常路径和异常路径
- Controller 层：**必须**覆盖参数校验失败（400）和正常响应（200）
- Mapper 层：**必须**覆盖自定义 XML 查询（分页 + 动态条件）
- 全局覆盖率目标：≥ 70%

### 禁止事项

- **禁止**在测试中连接真实数据库或 Redis
- **禁止**测试方法间共享可变状态（每个 `@Test` 独立）
- **禁止**使用 `Thread.sleep()` 等待异步结果
- **禁止**在 `src/test` 外写 `main` 方法做手动验证

### 运行命令

| 命令 | 用途 |
|------|------|
| `mvn clean test` | 运行全部单元测试 |
| `mvn test -pl -Dtest=UserServiceImplTest` | 运行指定测试类 |
| `mvn test -pl -Dtest=UserServiceImplTest#register*` | 运行指定测试方法 |

---

## 强制规范

### Java 17
- **禁止**使用 `var` 和 `Record`
- 多行 SQL / JSON 模板 **必须**使用文本块 `"""..."""`
- 推荐使用 `switch` / `instanceof` 模式匹配替代显式强转

### MyBatis Plus
- 主键策略：业务表 `IdType.ASSIGN_ID`（雪花），状态表 `IdType.AUTO`（自增）
- 逻辑删除字段统一命名 `deleted` + `@TableLogic`
- **禁止** `select *`，使用 `LambdaQueryWrapper.select(...)` 显式指定列
- **所有**列表查询必须使用 `Page<T>` 物理分页，禁止内存分页（Filter/Slice）
- 分页插件：`PaginationInnerInterceptor(DbType.MYSQL)`，依赖 `mybatis-plus-jsqlparser`
- 字段自动填充：`MyMetaObjectHandler` 处理 `createTime` / `updateTime`

### Redis 缓存规范

#### 客户端与序列化
- 客户端：Lettuce（Spring Boot 默认）
- 模板：**必须**使用 `StringRedisTemplate`（`RedisConfig` 中配置了 JSON 序列化器）
- **禁止**使用 `RedisTemplate<Object, Object>` 或 JDK 序列化

#### Key 命名规范
- 格式：`应用名:模块:业务:标识`
- 分隔符统一为冒号 `:`，禁止混用 `:` 和 `::` 或 `/`
- 示例：

| Key | 说明 |
|-----|------|
| `aloha:auth:refresh:{userId}` | 用户 refresh token |
| `aloha:coffee-bean:{userId}:{id}` | 咖啡豆单条缓存 |
| `aloha:coffee-bean:page:{userId}:v{ver}:{hash}` | 咖啡豆列表缓存 |
| `aloha:coffee-bean:version:{userId}` | 列表缓存版本号 |

#### 缓存模式：Cache Aside（默认）
- **读**：先查缓存 → 命中返回 → 未命中查 DB → 写缓存 → 返回
- **写**：先写 DB → 再失效缓存（**禁止**先删缓存再写 DB）
- **禁止**使用 Spring Cache 抽象（`@Cacheable` / `@CacheEvict`）做复杂业务缓存，简单 KV 可酌情使用

#### TTL 设计原则
| 缓存类型 | 建议 TTL | 理由 |
|----------|----------|------|
| 单条详情 | 30min ~ 1h | 数据变更频率低，较长时间减少 DB 压力 |
| 列表/分页 | 3min ~ 5min | 分页数据受新增/删除影响大，短 TTL 保证新鲜度 |
| 空值标记 | 30s ~ 1min | 防穿透，短期拦截即可，过长会延迟"数据出现" |
| 版本号/计数器 | ≥ 24h | 远大于关联缓存 TTL，避免意外过期 |
| 认证 Token | 按业务（7d） | 与 JWT 有效期对齐 |

- **所有 Key 必须设置 TTL**，严禁持久保留（`TimeUnit` / `Duration` 均可）
- **所有 TTL 必须定义为 `static final` 常量**，禁止魔法数字

#### 缓存穿透防护（Null Object Pattern）
- 查询不存在的 ID 时，**必须**缓存空值标记（如 `"__NULL__"`），设短 TTL（30s~1min）
- 命中空值缓存时直接返回"不存在"，不再穿透到数据库
- 空值标记定义为 `private static final String` 常量

```java
// 反序列化侧 — 命中空值标记直接拦截
if (NULL_MARKER.equals(cached)) {
    throw new BusinessException("资源不存在");
}
// 序列化侧 — 查不到资源时缓存空值
try {
    bean = queryFromDB(id);
} catch (BusinessException e) {
    redisTemplate.opsForValue().set(key, NULL_MARKER, NULL_TTL);
    throw e;
}
```

#### 列表缓存批量失效（版本号机制）
- 列表/分页缓存参数组合多、无法逐 key 删除，**必须**用版本号实现批量失效
- 写操作 `INCR` 版本号使旧 key 不可达，由 TTL 自然淘汰
- **禁止**使用 `KEYS *` 或 `SCAN` 遍历删除（阻塞 Redis）
- 版本号初始化必须用 `setIfAbsent`，TTL 设为远大于列表缓存 TTL 的值

```java
// 构建 key 时嵌入版本号
long version = getOrInitVersion(userId);
String key = "aloha:module:page:" + userId + ":v" + version + ":" + queryHash;

// 写操作 — INCR 版本号批量失效
redisTemplate.opsForValue().increment(versionKey, 1);
```

#### 序列化/反序列化安全（纵深防御）
- **序列化失败**（`serialize` 返回 null）：**禁止**将 null 写入缓存，必须跳过 set 操作，业务正常返回 DB 数据
- **反序列化失败**（`deserialize` 返回 null）：**必须**删除该脏 key（防止持续命中脏数据），`log.warn` 记录，降级查 DB
- 序列化/反序列化方法本身失败时 **必须** `log.error("msg", e)` 输出完整堆栈
- 使用 Jackson `ObjectMapper` + `TypeReference` 处理泛型反序列化（如 `Page<T>`）

#### Redis 不可用容错
- 读缓存操作 **必须** try-catch，Redis 不可用时降级查 DB，不得阻断主流程
- 写缓存/失效缓存操作 **必须** try-catch，异常仅记录 ERROR 日志，不得回滚数据库事务
- 降级行为需记录 WARN 日志

#### 测试
- 单元测试允许 Mock `StringRedisTemplate`
- 集成测试允许使用 Testcontainers Redis 或 Embedded Redis
- **禁止**连接生产 Redis 进行测试

#### 禁止事项
- **禁止**在 Service 层直接操作 `Jedis` / `Lettuce` 原生连接
- **禁止**使用 `KEYS *` 或 `SCAN` 做业务缓存失效
- **禁止**将缓存 TTL 硬编码为魔法数字
- **禁止**序列化失败后将 null 写入缓存（产生脏数据）
- **禁止**缓存 Key 不设 TTL（导致内存泄漏）
- **禁止**在缓存中存储用户密码、Token 明文等敏感信息（Token 可存，密码不可）
- **禁止**先删缓存再写 DB（导致并发下读到旧数据回填缓存）

### Spring 事务管理
- 事务注解：**仅**在 Service 层使用 `@Transactional`，Controller 与 Mapper 层禁止使用
- 写操作（insert/update/delete）：**必须**标注 `@Transactional(rollbackFor = Exception.class)`，确保任意异常触发回滚
- 纯读操作：**禁止**标注 `@Transactional`，Spring 不会为读操作开启事务，减少不必要的 AOP 开销
- 事务边界：一次 RPC / 一次 Controller 请求 = 一次事务，**禁止**跨请求共享事务
- **禁止**在事务内执行以下阻塞操作：
  - 远程 HTTP / RPC 调用
  - 大文件 IO
  - 发送消息（MQ / 邮件 / 短信）
  - 长时间持锁的 Redis 操作
- **禁止**使用 `Propagation.REQUIRES_NEW` 嵌套事务（除非你确切知道为何需要独立的物理事务）
- **禁止**在 Service 中捕获异常后吞掉——要么抛出去触发回滚，要么显式 `TransactionAspectSupport.currentTransactionStatus().setRollbackOnly()`
- 默认所有接口需鉴权，白名单在 `SecurityConfig` 中显式放行
- 方法级权限用 `@PreAuthorize("hasAuthority('...')")`
- **禁止**在 Controller 中手动解析 JWT，统一通过 `SecurityUtils.getCurrentUserId()` 获取当前用户

### JWT 与认证
- 签名算法：HMAC-SHA256 (HS256)
- access token 有效期：30min（`jwt.access-expiration`）
- refresh token 有效期：7d（`jwt.refresh-expiration`），存入 Redis `aloha:auth:refresh:{userId}`
- 改密 / 注销 / 登出时删除 Redis 中的 refresh token，使其立即失效
- 刷新令牌时滚动替换（旧 token 被新 token 覆盖）
- Controller 通过 `SecurityUtils.getCurrentUserId()` 获取当前用户 ID

### Swagger
- **仅 dev 环境开放**：`application.yml` 默认关闭，`application-dev.yml` 覆盖开启
- SecurityConfig 白名单需包含：`/swagger-ui/**`、`/swagger-ui.html`、`/v3/api-docs/**`、`/webjars/**`

---

## 日志与异常

| 级别  | 使用场景 | 要求 |
|-------|----------|------|
| INFO  | 关键业务节点与生命周期事件 | — |
| WARN  | 可恢复的业务异常、非法入参 | — |
| ERROR | 系统级故障（DB 断连、第三方崩溃）| **必须**输出完整堆栈 `log.error("msg", e)` |

- 全局异常：`@RestControllerAdvice` 拦截 → `BusinessException` → `Result.fail()` 提示
- 日志注入：统一 Lombok `@Slf4j` 注解
- **禁止** `System.out.println()` / `System.err.println()` / `e.printStackTrace()`

---

## 企业级安全防范与高并发防御

### SQL 注入绝对防御
- **MyBatis / MyBatis-Plus:** 变量绑定必须使用 `#{param}`。**严禁使用 `${param}`**，除非是动态列名排序（且该列名必须经过白名单校验）。
- **JPA:** 必须使用 JPQL 命名参数（`:param`）或原生 SQL 显式参数绑定。

### 数据纵深防御
- 所有外部接口入参必须加校验注解（如 `@NotBlank`, `@Size`, `@Min`）。
- **越权风险防御 (IDOR):** 在执行删除、更新、查看敏感资源操作前，**必须跨表校验**“当前登录用户的 UserID”与“被操作资源的 OwnerID”是否一致，严禁盲目信任前端传来的资源 ID。
- 防范并发击穿：对于扣减库存、账户扣款等金钱相关操作，必须使用数据库乐观锁（`version` 字段）或 Redis 分布式锁，严禁在微服务中使用本地 `synchronized`。

---

## 编码风格

- 遵循 **阿里巴巴 Java 开发手册（黄山版）**
- 缩进 4 空格，**禁止** Tab
- 命名规范：

| 范围     | 风格                | 示例                  |
|----------|---------------------|-----------------------|
| 类名     | 大驼峰（PascalCase）| `CoffeeBeanService`   |
| 方法/变量 | 小驼峰（camelCase） | `findById`            |
| 常量     | 全大写下划线         | `MAX_RETRY_COUNT`     |
| 数据库   | 小写下划线（snake_case）| `coffee_bean`      |

---

## AI 与人类工程师的交互契约

- **语言偏好:** 你必须完全使用**流畅、专业的中文（简体中文）**来解释你的代码设计意图、架构演进思路。但技术专有名词（如 Spring Boot, Bean, JVM, GC, Record, Stream）应保留其英文原生写法。
- **先审查，后输出:** 在你直接给出大段重构代码之前，如果发现现有项目代码中存在线程安全隐患、性能大坑或违反本规范的“代码坏味道（Code Smell）”，请**先用列表指出问题**，得到确认后再行动。
- **拒绝代码碎片:** 严禁在代码中使用 `// TODO: 此处省略其余代码`。除非人类明确要求只提供片段，否则你必须提供**结构完整、可直接通过编译**的完整代码类文件。
