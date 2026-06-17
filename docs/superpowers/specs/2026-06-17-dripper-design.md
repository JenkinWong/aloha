# 咖啡滤杯（Dripper）增删改查功能设计

**日期**: 2026-06-17  
**分支**: feature/dripper  
**类型**: 新功能

---

## 概述

在现有 Aloha 后端服务中添加咖啡滤杯（dripper）资源管理，支持用户对滤杯进行分页查询、详情查看、新增、编辑、删除、归档、还原、排序调整等操作。完全对标现有 CoffeeBean 模块的分层架构和编码风格。

### 与 CoffeeBean 的差异

| 项目 | CoffeeBean | Dripper |
|------|-----------|---------|
| 缓存 | Redis Cache Aside + 版本号批量失效 | **无缓存**（直接查 DB） |
| 克隆 | 支持 | **不支持** |
| 排序 | 无（按 create_time DESC） | 支持 sort_order 自定义排序 |
| 归档/还原 | 支持 | 支持 |

---

## 数据库设计

### 表：dripper

```sql
CREATE TABLE IF NOT EXISTS dripper (
    id              BIGINT         NOT NULL PRIMARY KEY COMMENT '雪花主键',
    user_id         BIGINT         NOT NULL COMMENT '用户ID',
    name            VARCHAR(128)   NOT NULL COMMENT '滤杯名称',
    material        VARCHAR(64)    DEFAULT NULL COMMENT '材质',
    type            VARCHAR(64)    DEFAULT NULL COMMENT '滤杯类型',
    brand           VARCHAR(128)   DEFAULT NULL COMMENT '品牌',
    price           DECIMAL(10,2)  DEFAULT NULL COMMENT '购入价格',
    purchase_date   DATE           DEFAULT NULL COMMENT '购入日期',
    sort_order      INT            NOT NULL DEFAULT 0 COMMENT '排序序号',
    remark          VARCHAR(512)   DEFAULT NULL COMMENT '备注',
    archived        TINYINT        NOT NULL DEFAULT 0 COMMENT '1=已归档, 0=正常',
    create_time     DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time     DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted         TINYINT        NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0=未删除, 1=已删除',
    INDEX idx_user_id (user_id),
    INDEX idx_material (material),
    INDEX idx_type (type),
    INDEX idx_brand (brand)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='滤杯表';
```

### 字段说明

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| id | bigint PK | ✅ | 雪花 ID |
| user_id | bigint INDEX | ✅ | 所属用户，数据隔离 |
| name | varchar(128) | ✅ | 滤杯名称 |
| material | varchar(64) | 可选 | 陶瓷/塑料/金属/玻璃/树脂等 |
| type | varchar(64) | 可选 | 锥形 V60/平底/扇形/折纸等 |
| brand | varchar(128) | 可选 | 品牌 |
| price | decimal(10,2) | 可选 | 购入价格 |
| purchase_date | date | 可选 | 购入日期 |
| sort_order | int | ✅ | 排序序号，默认 0 |
| remark | varchar(512) | 可选 | 备注 |
| archived | tinyint | ✅ | 1=已归档, 0=正常 |
| create_time | datetime | ✅ | 自动填充 |
| update_time | datetime | ✅ | 自动填充 |
| deleted | tinyint | ✅ | 逻辑删除（@TableLogic） |

---

## API 设计

基础路径：`/api/v1/drippers`（受 `server.servlet.context-path=/aloha` 前缀影响）

### 端点一览

| 方法 | 路径 | 说明 | 需登录 |
|------|------|------|--------|
| GET | `/api/v1/drippers` | 分页列表 + 多维筛选 | ✅ |
| GET | `/api/v1/drippers/archived` | 已归档分页列表 | ✅ |
| GET | `/api/v1/drippers/{id}` | 查看详情 | ✅ |
| POST | `/api/v1/drippers` | 新增 | ✅ |
| PUT | `/api/v1/drippers/{id}` | 编辑 | ✅ |
| DELETE | `/api/v1/drippers/{id}` | 删除（逻辑删除） | ✅ |
| POST | `/api/v1/drippers/{id}/archive` | 归档 | ✅ |
| POST | `/api/v1/drippers/{id}/restore` | 还原 | ✅ |
| PUT | `/api/v1/drippers/{id}/sort` | 调整排序 | ✅ |

### 分页查询 `GET /api/v1/drippers`

**查询参数**：`DripperPageQuery`

| 参数 | 类型 | 默认值 | 说明 |
|------|------|--------|------|
| page | int | 1 | 页码，从 1 开始 |
| size | int | 10 | 每页条数 |
| keyword | String | — | 关键词（模糊匹配 name/brand） |
| material | String | — | 材质精确匹配 |
| type | String | — | 类型精确匹配 |
| brand | String | — | 品牌精确匹配 |

**排序**：`sort_order ASC, create_time DESC`

**筛选逻辑**：仅查询 `deleted=0 AND archived=0 AND user_id=当前用户` 的记录，传入的筛选条件均为可选项，传值即精确匹配（keyword 为模糊匹配）。

### 归档列表 `GET /api/v1/drippers/archived`

参数同分页查询，但查询 `archived=1` 的记录。排序规则相同。

### 详情 `GET /api/v1/drippers/{id}`

返回滤杯详情，需校验用户归属和未逻辑删除。不存在或不属于当前用户时返回 "滤杯不存在"。

### 新增 `POST /api/v1/drippers`

**请求体**：`DripperCreateRequest`

| 字段 | 校验 | 说明 |
|------|------|------|
| name | `@NotBlank` | 名称必填 |
| sortOrder | `@NotNull` | 排序序号，默认 0 |
| material | — | 可选 |
| type | — | 可选 |
| brand | — | 可选 |
| price | `@DecimalMin("0.01")` | 可选，若填则必须 >0 |
| purchaseDate | — | 可选 |
| remark | — | 可选 |

### 编辑 `PUT /api/v1/drippers/{id}`

**请求体**：`DripperUpdateRequest`（继承 `DripperCreateRequest`，字段相同）

全字段更新。已归档的滤杯不允许编辑。

### 删除 `DELETE /api/v1/drippers/{id}`

逻辑删除。已归档的滤杯不允许删除，需先还原。

### 归档 `POST /api/v1/drippers/{id}/archive`

将 `archived` 置为 1。归档后不可编辑、删除，list 不可见。

### 还原 `POST /api/v1/drippers/{id}/restore`

将 `archived` 置为 0。还原后恢复正常。

### 排序 `PUT /api/v1/drippers/{id}/sort`

**请求体**：`DripperSortRequest`

| 字段 | 校验 | 说明 |
|------|------|------|
| targetPosition | `@NotNull @Min(0)` | 目标排序位置（从 0 开始） |

**逻辑**：将指定滤杯的 `sort_order` 更新为目标位置。

---

## 代码结构

完全对标现有 CoffeeBean 模块的分层模式：

```
src/main/java/com/aloha/
├── model/entity/Dripper.java              # extends BaseEntity + @TableName("dripper")
├── model/dto/DripperCreateRequest.java    # 新增入参 + JSR-303 校验
├── model/dto/DripperUpdateRequest.java    # 编辑入参，extends DripperCreateRequest
├── model/dto/DripperPageQuery.java        # 分页查询入参
├── model/dto/DripperSortRequest.java      # 排序调整入参
├── model/vo/DripperVO.java                # 响应 VO + @Builder
├── mapper/DripperMapper.java              # extends BaseMapper<Dripper>
├── service/DripperService.java            # 接口
├── service/impl/DripperServiceImpl.java   # 实现（无缓存，直接查 DB）
└── controller/DripperController.java      # REST 控制器

src/main/resources/
├── mapper/DripperMapper.xml               # 分页查询 + 归档查询 SQL
└── sql/dripper.sql                        # 建表 DDL
```

### DripperServiceImpl 要点

- **无 Redis 依赖**：不注入 `StringRedisTemplate`、`ObjectMapper`、`CacheVersionManager`
- **直接查 DB**：所有查询走 MyBatis Plus + Mapper XML
- **事务**：写操作标注 `@Transactional(rollbackFor = Exception.class)`
- **数据隔离**：所有方法校验 `userId`，通过 `getOwnedDripper()` 验证归属
- **归档保护**：`checkNotArchived()` 在编辑/删除时拦截已归档滤杯

---

## 测试设计

参照 `CoffeeBeanControllerTest` 的 `@SpringBootTest` + `@MockBean` 模式：

```
src/test/java/com/aloha/controller/DripperControllerTest.java
```

**覆盖场景**：

| 端点 | 正常路径 | 异常路径 |
|------|----------|----------|
| GET /drippers | 默认分页 → 200 | — |
| GET /drippers/archived | 归档列表 → 200 | — |
| GET /drippers/{id} | 详情 → 200 | 不存在 → 500 |
| POST /drippers | 新增 → 200 | 名称为空 → 400，价格为负 → 400 |
| PUT /drippers/{id} | 编辑 → 200 | 不存在 → 500 |
| DELETE /drippers/{id} | 删除 → 200 | 不存在 → 500 |
| POST /…/archive | 归档 → 200 | — |
| POST /…/restore | 还原 → 200 | — |
| PUT /…/sort | 排序 → 200 | 目标位置为负 → 400 |

---

## 边界条件与约束

- **逻辑删除**：由 MyBatis Plus `@TableLogic` 自动处理，删除操作自动转为 `UPDATE deleted=1`
- **已归档不可删除**：需先还原。Service 层在 `checkNotArchived()` 中拦截
- **已归档不可编辑**：同上
- **用户数据隔离**：所有操作均通过 `SecurityUtils.getCurrentUserId()` 获取当前用户，Service 层校验 `userId` 一致性
- **排序默认值**：新增时若未传 `sortOrder`，默认 0
- **无缓存**：查询直连 DB，无 Redis 依赖
- **无克隆**：滤杯没有克隆功能
