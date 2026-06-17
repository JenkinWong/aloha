# 咖啡滤杯 Dripper 功能实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 为 Aloha 后端添加咖啡滤杯（dripper）资源的完整增删改查管理，支持归档/还原和自定义排序。

**Architecture:** 完全对标现有 CoffeeBean 模块的分层架构（Entity → Mapper → Service → Controller），但不引入 Redis 缓存，不带克隆功能。所有查询直连 DB，使用 MyBatis Plus 物理分页，写操作走 `@Transactional`。

**Tech Stack:** Java 17, Spring Boot 3.3.x, MyBatis Plus 3.5.x, MySQL 8.x, JUnit 5, Mockito, AssertJ

## Global Constraints

- 遵循项目 CLAUDE.md 中规定的所有编码规范（分层架构、命名规范、事务管理、禁止事项）
- Java 17：禁止 `var` 和 `Record`，使用文本块 `"""..."""`
- MyBatis Plus：主键 `IdType.ASSIGN_ID`，逻辑删除 `@TableLogic`，物理分页 `Page<T>`
- 禁止 `select *`，禁止在 Java 中拼接 SQL，禁止 `System.out.println()` / `e.printStackTrace()`
- 测试：Controller 层用 `@SpringBootTest` + `@MockBean`，测试类和测试方法命名遵循规范
- 所有 TTL 定义为 `static final` 常量，所有 Key 必须设置 TTL（本模块不涉及缓存）
- 写操作必须标注 `@Transactional(rollbackFor = Exception.class)`，纯读操作不标注

---

### Task 1: 数据库 DDL

**Files:**
- Create: `src/main/resources/sql/dripper.sql`

**Interfaces:**
- Produces: `dripper` 表结构，后续 Entity 映射依赖

- [ ] **Step 1: 创建建表 SQL 文件**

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

- [ ] **Step 2: 提交**

```bash
git add src/main/resources/sql/dripper.sql
git commit -m "feat: 添加 dripper 表建表 DDL"
```

---

### Task 2: Entity 实体类

**Files:**
- Create: `src/main/java/com/aloha/model/entity/Dripper.java`

**Interfaces:**
- Produces: `Dripper` 类，extends `BaseEntity`，映射 `dripper` 表
- Later tasks reference: `Dripper.class` 作为 Mapper 泛型、Service 返回值

- [ ] **Step 1: 创建 Dripper 实体**

```java
package com.aloha.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 滤杯实体，映射 dripper 表。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("dripper")
public class Dripper extends BaseEntity {

    /** 所属用户 ID */
    private Long userId;

    /** 滤杯名称 */
    private String name;

    /** 材质（陶瓷/塑料/金属/玻璃/树脂等） */
    private String material;

    /** 滤杯类型（锥形 V60/平底/扇形/折纸等） */
    private String type;

    /** 品牌 */
    private String brand;

    /** 购入价格（元） */
    private BigDecimal price;

    /** 购入日期 */
    private LocalDate purchaseDate;

    /** 排序序号 */
    private Integer sortOrder;

    /** 备注 */
    private String remark;

    /** 1=已归档, 0=正常 */
    private Integer archived;
}
```

- [ ] **Step 2: 提交**

```bash
git add src/main/java/com/aloha/model/entity/Dripper.java
git commit -m "feat: 添加 Dripper 实体类"
```

---

### Task 3: DTO 入参类

**Files:**
- Create: `src/main/java/com/aloha/model/dto/DripperCreateRequest.java`
- Create: `src/main/java/com/aloha/model/dto/DripperUpdateRequest.java`
- Create: `src/main/java/com/aloha/model/dto/DripperPageQuery.java`
- Create: `src/main/java/com/aloha/model/dto/DripperSortRequest.java`

**Interfaces:**
- Produces: 4 个 DTO 类，供 Controller 和 Service 使用
- DripperCreateRequest fields: name, material, type, brand, price, purchaseDate, sortOrder, remark
- DripperUpdateRequest extends DripperCreateRequest
- DripperPageQuery fields: page, size, keyword, material, type, brand
- DripperSortRequest fields: targetPosition

- [ ] **Step 1: 创建 DripperCreateRequest**

```java
package com.aloha.model.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 新增滤杯的入参。
 */
@Data
public class DripperCreateRequest {

    /** 名称（必填） */
    @NotBlank(message = "名称不能为空")
    private String name;

    /** 材质（陶瓷/塑料/金属/玻璃/树脂等） */
    private String material;

    /** 滤杯类型（锥形 V60/平底/扇形/折纸等） */
    private String type;

    /** 品牌 */
    private String brand;

    /** 购入价格（元，若填则必须 >0） */
    @DecimalMin(value = "0.01", message = "价格必须大于0")
    private BigDecimal price;

    /** 购入日期 */
    private LocalDate purchaseDate;

    /** 排序序号 */
    @NotNull(message = "排序序号不能为空")
    private Integer sortOrder;

    /** 备注 */
    private String remark;
}
```

- [ ] **Step 2: 创建 DripperUpdateRequest**

```java
package com.aloha.model.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 编辑滤杯的入参，字段与新增相同。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class DripperUpdateRequest extends DripperCreateRequest {
}
```

- [ ] **Step 3: 创建 DripperPageQuery**

```java
package com.aloha.model.dto;

import jakarta.validation.constraints.Min;
import lombok.Data;

/**
 * 滤杯分页查询入参。
 * <p>
 * 除分页参数外，所有筛选条件均为可选，传值即精确匹配（keyword 为模糊匹配）。
 */
@Data
public class DripperPageQuery {

    /** 页码，从 1 开始 */
    @Min(value = 1, message = "页码从1开始")
    private Integer page = 1;

    /** 每页条数 */
    @Min(value = 1, message = "每页至少1条")
    private Integer size = 10;

    /** 关键词（模糊匹配名称/品牌） */
    private String keyword;

    /** 材质精确匹配 */
    private String material;

    /** 滤杯类型精确匹配 */
    private String type;

    /** 品牌精确匹配 */
    private String brand;
}
```

- [ ] **Step 4: 创建 DripperSortRequest**

```java
package com.aloha.model.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 滤杯排序调整入参。
 */
@Data
public class DripperSortRequest {

    /** 目标排序位置（从 0 开始） */
    @NotNull(message = "目标位置不能为空")
    @Min(value = 0, message = "目标位置不能为负数")
    private Integer targetPosition;
}
```

- [ ] **Step 5: 编译验证**

```bash
mvn clean compile -q
```

- [ ] **Step 6: 提交**

```bash
git add src/main/java/com/aloha/model/dto/DripperCreateRequest.java \
        src/main/java/com/aloha/model/dto/DripperUpdateRequest.java \
        src/main/java/com/aloha/model/dto/DripperPageQuery.java \
        src/main/java/com/aloha/model/dto/DripperSortRequest.java
git commit -m "feat: 添加 Dripper 相关 DTO 入参类"
```

---

### Task 4: VO 响应类

**Files:**
- Create: `src/main/java/com/aloha/model/vo/DripperVO.java`

**Interfaces:**
- Produces: `DripperVO` 类，使用 `@Builder` 注解
- Service.toVO() 方法输出此类型，Controller 返回此类型

- [ ] **Step 1: 创建 DripperVO**

```java
package com.aloha.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 滤杯响应对象。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DripperVO {

    /** 主键 ID */
    private Long id;

    /** 滤杯名称 */
    private String name;

    /** 材质 */
    private String material;

    /** 滤杯类型 */
    private String type;

    /** 品牌 */
    private String brand;

    /** 购入价格（元） */
    private BigDecimal price;

    /** 购入日期 */
    private LocalDate purchaseDate;

    /** 排序序号 */
    private Integer sortOrder;

    /** 备注 */
    private String remark;

    /** 创建时间（yyyy-MM-dd） */
    private String createTime;

    /** 更新时间（yyyy-MM-dd） */
    private String updateTime;
}
```

- [ ] **Step 2: 编译验证**

```bash
mvn clean compile -q
```

- [ ] **Step 3: 提交**

```bash
git add src/main/java/com/aloha/model/vo/DripperVO.java
git commit -m "feat: 添加 DripperVO 响应类"
```

---

### Task 5: Mapper 接口与 XML

**Files:**
- Create: `src/main/java/com/aloha/mapper/DripperMapper.java`
- Create: `src/main/resources/mapper/DripperMapper.xml`

**Interfaces:**
- Produces: `DripperMapper` 接口 + 两个自定义分页查询
- `selectPageWithFilter(Page<Dripper> page, Long userId, DripperPageQuery query)` — 未归档分页
- `selectArchivedPage(Page<Dripper> page, Long userId, DripperPageQuery query)` — 已归档分页
- Service 通过 `dripperMapper.selectPageWithFilter(...)` 调用

- [ ] **Step 1: 创建 DripperMapper 接口**

```java
package com.aloha.mapper;

import com.aloha.model.dto.DripperPageQuery;
import com.aloha.model.entity.Dripper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Param;

/**
 * 滤杯 Mapper，继承 MyBatis Plus BaseMapper。
 * <p>
 * 自定义复杂查询在对应的 XML 文件中实现。
 */
public interface DripperMapper extends BaseMapper<Dripper> {

    /**
     * 分页查询未归档的滤杯。
     *
     * @param page   MyBatis Plus 分页对象
     * @param userId 当前用户 ID
     * @param query  分页 + 筛选条件
     * @return 分页结果，按 sort_order ASC, create_time DESC 排序
     */
    Page<Dripper> selectPageWithFilter(Page<Dripper> page,
                                       @Param("userId") Long userId,
                                       @Param("query") DripperPageQuery query);

    /**
     * 分页查询已归档的滤杯。
     *
     * @param page   MyBatis Plus 分页对象
     * @param userId 当前用户 ID
     * @param query  分页 + 筛选条件
     * @return 分页结果，按 sort_order ASC, create_time DESC 排序
     */
    Page<Dripper> selectArchivedPage(Page<Dripper> page,
                                     @Param("userId") Long userId,
                                     @Param("query") DripperPageQuery query);
}
```

- [ ] **Step 2: 创建 DripperMapper.xml**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN"
        "http://mybatis.org/dtd/mybatis-3-mapper.dtd">
<mapper namespace="com.aloha.mapper.DripperMapper">

    <select id="selectPageWithFilter" resultType="com.aloha.model.entity.Dripper">
        SELECT id, user_id, name, material, type, brand, price, purchase_date,
               sort_order, remark, archived, create_time, update_time
        FROM dripper
        WHERE deleted = 0 AND archived = 0 AND user_id = #{userId}
        <if test="query.keyword != null and query.keyword != ''">
            AND (name LIKE CONCAT('%', #{query.keyword}, '%')
                 OR brand LIKE CONCAT('%', #{query.keyword}, '%'))
        </if>
        <if test="query.material != null and query.material != ''">
            AND material = #{query.material}
        </if>
        <if test="query.type != null and query.type != ''">
            AND type = #{query.type}
        </if>
        <if test="query.brand != null and query.brand != ''">
            AND brand = #{query.brand}
        </if>
        ORDER BY sort_order ASC, create_time DESC
    </select>

    <select id="selectArchivedPage" resultType="com.aloha.model.entity.Dripper">
        SELECT id, user_id, name, material, type, brand, price, purchase_date,
               sort_order, remark, archived, create_time, update_time
        FROM dripper
        WHERE deleted = 0 AND archived = 1 AND user_id = #{userId}
        <if test="query.keyword != null and query.keyword != ''">
            AND (name LIKE CONCAT('%', #{query.keyword}, '%')
                 OR brand LIKE CONCAT('%', #{query.keyword}, '%'))
        </if>
        <if test="query.material != null and query.material != ''">
            AND material = #{query.material}
        </if>
        <if test="query.type != null and query.type != ''">
            AND type = #{query.type}
        </if>
        <if test="query.brand != null and query.brand != ''">
            AND brand = #{query.brand}
        </if>
        ORDER BY sort_order ASC, create_time DESC
    </select>

</mapper>
```

- [ ] **Step 3: 编译验证**

```bash
mvn clean compile -q
```

- [ ] **Step 4: 提交**

```bash
git add src/main/java/com/aloha/mapper/DripperMapper.java \
        src/main/resources/mapper/DripperMapper.xml
git commit -m "feat: 添加 DripperMapper 接口及 XML 分页查询"
```

---

### Task 6: Service 接口

**Files:**
- Create: `src/main/java/com/aloha/service/DripperService.java`

**Interfaces:**
- Produces: 9 个方法签名
  - `IPage<DripperVO> page(Long userId, DripperPageQuery query)`
  - `IPage<DripperVO> archivedPage(Long userId, DripperPageQuery query)`
  - `DripperVO findById(Long userId, Long id)`
  - `DripperVO create(Long userId, DripperCreateRequest request)`
  - `DripperVO update(Long userId, Long id, DripperUpdateRequest request)`
  - `void delete(Long userId, Long id)`
  - `void archive(Long userId, Long id)`
  - `void restore(Long userId, Long id)`
  - `void updateSort(Long userId, Long id, DripperSortRequest request)`
- ServiceImpl 实现此接口

- [ ] **Step 1: 创建 DripperService 接口**

```java
package com.aloha.service;

import com.aloha.common.BusinessException;
import com.aloha.model.dto.DripperCreateRequest;
import com.aloha.model.dto.DripperPageQuery;
import com.aloha.model.dto.DripperSortRequest;
import com.aloha.model.dto.DripperUpdateRequest;
import com.aloha.model.vo.DripperVO;
import com.baomidou.mybatisplus.core.metadata.IPage;

/**
 * 滤杯服务接口。
 * <p>
 * 所有方法均需要传入 {@code userId}，由 Service 层校验数据所有权，确保用户间数据隔离。
 * 本模块不使用 Redis 缓存，查询直连 DB。
 */
public interface DripperService {

    /**
     * 分页查询我的滤杯（仅未归档）。
     *
     * @param userId 当前用户 ID
     * @param query  分页 + 筛选条件（关键词、材质、类型、品牌）
     * @return 分页结果，按 sort_order ASC, create_time DESC 排序
     */
    IPage<DripperVO> page(Long userId, DripperPageQuery query);

    /**
     * 分页查询已归档的滤杯。
     *
     * @param userId 当前用户 ID
     * @param query  分页 + 筛选条件
     * @return 分页结果，按 sort_order ASC, create_time DESC 排序
     */
    IPage<DripperVO> archivedPage(Long userId, DripperPageQuery query);

    /**
     * 查看滤杯详情。
     *
     * @param userId 当前用户 ID
     * @param id     滤杯 ID
     * @return 滤杯信息
     * @throws BusinessException 滤杯不存在或不属于当前用户
     */
    DripperVO findById(Long userId, Long id);

    /**
     * 新增滤杯。
     *
     * @param userId  当前用户 ID
     * @param request 名称、排序序号为必填，其余可选
     * @return 创建后的滤杯信息
     */
    DripperVO create(Long userId, DripperCreateRequest request);

    /**
     * 编辑滤杯（全字段更新）。
     * <p>
     * 已归档的滤杯不允许编辑。
     *
     * @param userId  当前用户 ID
     * @param id      滤杯 ID
     * @param request 修改后的完整信息
     * @return 更新后的滤杯信息
     * @throws BusinessException 滤杯不存在、不属于当前用户、或已归档
     */
    DripperVO update(Long userId, Long id, DripperUpdateRequest request);

    /**
     * 删除滤杯（逻辑删除）。
     * <p>
     * 已归档的滤杯不允许删除，需先还原后再删除。
     *
     * @param userId 当前用户 ID
     * @param id     滤杯 ID
     * @throws BusinessException 滤杯不存在、不属于当前用户、或已归档
     */
    void delete(Long userId, Long id);

    /**
     * 归档滤杯。
     * <p>
     * 归档后该滤杯将从 list 中隐藏，且不允许编辑、删除。
     *
     * @param userId 当前用户 ID
     * @param id     滤杯 ID
     * @throws BusinessException 滤杯不存在或不属于当前用户
     */
    void archive(Long userId, Long id);

    /**
     * 从归档中还原滤杯。
     * <p>
     * 还原后恢复正常，可重新在 list 中展示及编辑。
     *
     * @param userId 当前用户 ID
     * @param id     滤杯 ID
     * @throws BusinessException 滤杯不存在或不属于当前用户
     */
    void restore(Long userId, Long id);

    /**
     * 调整滤杯排序位置。
     *
     * @param userId  当前用户 ID
     * @param id      滤杯 ID
     * @param request 目标排序位置
     * @throws BusinessException 滤杯不存在或不属于当前用户
     */
    void updateSort(Long userId, Long id, DripperSortRequest request);
}
```

- [ ] **Step 2: 编译验证**

```bash
mvn clean compile -q
```

- [ ] **Step 3: 提交**

```bash
git add src/main/java/com/aloha/service/DripperService.java
git commit -m "feat: 添加 DripperService 接口"
```

---

### Task 7: Service 实现

**Files:**
- Create: `src/main/java/com/aloha/service/impl/DripperServiceImpl.java`

**Interfaces:**
- Consumes: `DripperMapper.selectPageWithFilter()`, `DripperMapper.selectArchivedPage()`, `DripperMapper` CRUD 方法
- Produces: `DripperService` 的完整实现，不依赖 Redis

**关键点：**
- 不注入 `StringRedisTemplate`、`ObjectMapper`、`CacheVersionManager`
- 查询直接走 Mapper，无缓存读写
- 写操作标注 `@Transactional(rollbackFor = Exception.class)`
- `getOwnedDripper()` 校验归属
- `checkNotArchived()` 拦截已归档操作
- `fillBean()` 和 `toVO()` 复用方法

- [ ] **Step 1: 创建 DripperServiceImpl**

```java
package com.aloha.service.impl;

import com.aloha.common.BusinessException;
import com.aloha.mapper.DripperMapper;
import com.aloha.model.dto.DripperCreateRequest;
import com.aloha.model.dto.DripperPageQuery;
import com.aloha.model.dto.DripperSortRequest;
import com.aloha.model.dto.DripperUpdateRequest;
import com.aloha.model.entity.Dripper;
import com.aloha.model.vo.DripperVO;
import com.aloha.service.DripperService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;

/**
 * 滤杯服务实现。
 * <p>
 * 核心规则：
 * <ul>
 *   <li><b>数据隔离</b> — 所有查询/修改/删除均校验 {@code userId}，只能操作自己的滤杯</li>
 *   <li><b>逻辑删除</b> — MyBatis Plus {@code @TableLogic} 自动处理</li>
 *   <li><b>物理分页</b> — 列表查询走 {@link Page} + MySQL LIMIT，禁止内存分页</li>
 *   <li><b>归档</b> — 归档后不可编辑/删除，list 不可见，需先还原</li>
 *   <li><b>无缓存</b> — 查询直连 DB，不依赖 Redis</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DripperServiceImpl implements DripperService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final DripperMapper dripperMapper;

    // ==================== 查询 ====================

    @Override
    public IPage<DripperVO> page(Long userId, DripperPageQuery query) {
        Page<Dripper> page = new Page<>(query.getPage(), query.getSize());
        Page<Dripper> result = dripperMapper.selectPageWithFilter(page, userId, query);
        return result.convert(this::toVO);
    }

    @Override
    public IPage<DripperVO> archivedPage(Long userId, DripperPageQuery query) {
        Page<Dripper> page = new Page<>(query.getPage(), query.getSize());
        Page<Dripper> result = dripperMapper.selectArchivedPage(page, userId, query);
        return result.convert(this::toVO);
    }

    @Override
    public DripperVO findById(Long userId, Long id) {
        Dripper dripper = getOwnedDripper(userId, id);
        return toVO(dripper);
    }

    // ==================== 写操作 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DripperVO create(Long userId, DripperCreateRequest request) {
        Dripper dripper = new Dripper();
        dripper.setUserId(userId);
        fillBean(dripper, request);
        dripperMapper.insert(dripper);
        return toVO(dripper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DripperVO update(Long userId, Long id, DripperUpdateRequest request) {
        Dripper dripper = getOwnedDripper(userId, id);
        checkNotArchived(dripper);
        fillBean(dripper, request);
        dripperMapper.updateById(dripper);
        return toVO(dripper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long userId, Long id) {
        Dripper dripper = getOwnedDripper(userId, id);
        checkNotArchived(dripper);
        dripperMapper.deleteById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void archive(Long userId, Long id) {
        Dripper dripper = getOwnedDripper(userId, id);
        dripper.setArchived(1);
        dripperMapper.updateById(dripper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void restore(Long userId, Long id) {
        Dripper dripper = getOwnedDripper(userId, id);
        dripper.setArchived(0);
        dripperMapper.updateById(dripper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateSort(Long userId, Long id, DripperSortRequest request) {
        Dripper dripper = getOwnedDripper(userId, id);
        dripper.setSortOrder(request.getTargetPosition());
        dripperMapper.updateById(dripper);
    }

    // ==================== 复用方法 ====================

    /**
     * 获取属于当前用户的滤杯。
     */
    private Dripper getOwnedDripper(Long userId, Long id) {
        Dripper dripper = dripperMapper.selectById(id);
        if (dripper == null || !dripper.getUserId().equals(userId)) {
            throw new BusinessException("滤杯不存在");
        }
        return dripper;
    }

    /**
     * 校验滤杯未归档，已归档则抛异常。
     */
    private void checkNotArchived(Dripper dripper) {
        if (dripper.getArchived() != null && dripper.getArchived() == 1) {
            throw new BusinessException("已归档的滤杯不允许此操作，请先还原");
        }
    }

    /**
     * 将 DTO 字段写入 Entity（创建和更新共用）。
     */
    private void fillBean(Dripper dripper, DripperCreateRequest req) {
        dripper.setName(req.getName());
        dripper.setMaterial(req.getMaterial());
        dripper.setType(req.getType());
        dripper.setBrand(req.getBrand());
        dripper.setPrice(req.getPrice());
        dripper.setPurchaseDate(req.getPurchaseDate());
        dripper.setSortOrder(req.getSortOrder());
        dripper.setRemark(req.getRemark());
    }

    /**
     * Entity → VO 转换。
     */
    private DripperVO toVO(Dripper dripper) {
        return DripperVO.builder()
                .id(dripper.getId())
                .name(dripper.getName())
                .material(dripper.getMaterial())
                .type(dripper.getType())
                .brand(dripper.getBrand())
                .price(dripper.getPrice())
                .purchaseDate(dripper.getPurchaseDate())
                .sortOrder(dripper.getSortOrder())
                .remark(dripper.getRemark())
                .createTime(dripper.getCreateTime() != null ? dripper.getCreateTime().format(DATE_FMT) : null)
                .updateTime(dripper.getUpdateTime() != null ? dripper.getUpdateTime().format(DATE_FMT) : null)
                .build();
    }
}
```

- [ ] **Step 2: 编译验证**

```bash
mvn clean compile -q
```

- [ ] **Step 3: 提交**

```bash
git add src/main/java/com/aloha/service/impl/DripperServiceImpl.java
git commit -m "feat: 添加 DripperServiceImpl 实现"
```

---

### Task 8: Controller 控制器

**Files:**
- Create: `src/main/java/com/aloha/controller/DripperController.java`

**Interfaces:**
- Consumes: `DripperService` 的 9 个方法
- Produces: REST API `/api/v1/drippers` 下的 9 个端点

- [ ] **Step 1: 创建 DripperController**

```java
package com.aloha.controller;

import com.aloha.common.Result;
import com.aloha.model.dto.DripperCreateRequest;
import com.aloha.model.dto.DripperPageQuery;
import com.aloha.model.dto.DripperSortRequest;
import com.aloha.model.dto.DripperUpdateRequest;
import com.aloha.model.vo.DripperVO;
import com.aloha.security.SecurityUtils;
import com.aloha.service.DripperService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 滤杯接口 — 滤杯 CRUD + 分页筛选 + 归档/还原 + 排序。
 * <p>
 * 所有操作均需登录，通过 {@code SecurityUtils.getCurrentUserId()} 获取当前用户，
 * Service 层校验数据所有权，做到用户间数据隔离。
 */
@RestController
@RequestMapping("/api/v1/drippers")
@RequiredArgsConstructor
public class DripperController {

    private final DripperService dripperService;

    /**
     * 分页查询我的滤杯（仅未归档）。
     * <p>
     * 支持按关键词（名称/品牌模糊匹配）、材质、类型、品牌精确筛选。
     *
     * @param query 分页 + 筛选条件
     * @return 分页结果，按 sort_order ASC, create_time DESC 排序
     */
    @GetMapping
    public Result<IPage<DripperVO>> list(@Valid DripperPageQuery query) {
        return Result.success(dripperService.page(SecurityUtils.getCurrentUserId(), query));
    }

    /**
     * 分页查询已归档的滤杯。
     *
     * @param query 分页 + 筛选条件
     * @return 分页结果，按 sort_order ASC, create_time DESC 排序
     */
    @GetMapping("/archived")
    public Result<IPage<DripperVO>> archivedList(@Valid DripperPageQuery query) {
        return Result.success(dripperService.archivedPage(SecurityUtils.getCurrentUserId(), query));
    }

    /**
     * 查看滤杯详情。
     *
     * @param id 滤杯 ID
     * @return 滤杯信息
     */
    @GetMapping("/{id}")
    public Result<DripperVO> detail(@PathVariable Long id) {
        return Result.success(dripperService.findById(SecurityUtils.getCurrentUserId(), id));
    }

    /**
     * 新增滤杯。
     *
     * @param request 名称、排序序号为必填，其余可选
     * @return 创建后的滤杯信息
     */
    @PostMapping
    public Result<DripperVO> create(@Valid @RequestBody DripperCreateRequest request) {
        return Result.success(dripperService.create(SecurityUtils.getCurrentUserId(), request));
    }

    /**
     * 编辑滤杯。
     * <p>
     * 仅允许修改自己的滤杯，全字段更新。已归档的滤杯不允许编辑。
     *
     * @param id      滤杯 ID
     * @param request 修改后的完整信息
     * @return 更新后的滤杯信息
     */
    @PutMapping("/{id}")
    public Result<DripperVO> update(@PathVariable Long id,
                                    @Valid @RequestBody DripperUpdateRequest request) {
        return Result.success(dripperService.update(SecurityUtils.getCurrentUserId(), id, request));
    }

    /**
     * 删除滤杯（逻辑删除）。
     * <p>
     * 已归档的滤杯不允许删除，需先还原。
     *
     * @param id 滤杯 ID
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        dripperService.delete(SecurityUtils.getCurrentUserId(), id);
        return Result.success();
    }

    /**
     * 归档滤杯。
     * <p>
     * 归档后该滤杯将从 list 中隐藏，且不允许编辑、删除。
     *
     * @param id 滤杯 ID
     */
    @PostMapping("/{id}/archive")
    public Result<Void> archive(@PathVariable Long id) {
        dripperService.archive(SecurityUtils.getCurrentUserId(), id);
        return Result.success();
    }

    /**
     * 从归档中还原滤杯。
     * <p>
     * 还原后恢复正常，可重新在 list 中展示及编辑。
     *
     * @param id 滤杯 ID
     */
    @PostMapping("/{id}/restore")
    public Result<Void> restore(@PathVariable Long id) {
        dripperService.restore(SecurityUtils.getCurrentUserId(), id);
        return Result.success();
    }

    /**
     * 调整滤杯排序位置。
     *
     * @param id      滤杯 ID
     * @param request 目标排序位置（从 0 开始）
     */
    @PutMapping("/{id}/sort")
    public Result<Void> updateSort(@PathVariable Long id,
                                   @Valid @RequestBody DripperSortRequest request) {
        dripperService.updateSort(SecurityUtils.getCurrentUserId(), id, request);
        return Result.success();
    }
}
```

- [ ] **Step 2: 编译验证**

```bash
mvn clean compile -q
```

- [ ] **Step 3: 提交**

```bash
git add src/main/java/com/aloha/controller/DripperController.java
git commit -m "feat: 添加 DripperController 控制器"
```

---

### Task 9: Controller 单元测试

**Files:**
- Create: `src/test/java/com/aloha/controller/DripperControllerTest.java`

**Interfaces:**
- Consumes: `DripperController` 的所有端点
- Mock: `DripperService`

- [ ] **Step 1: 创建 DripperControllerTest**

```java
package com.aloha.controller;

import com.aloha.common.BusinessException;
import com.aloha.common.GlobalExceptionHandler;
import com.aloha.model.vo.DripperVO;
import com.aloha.service.DripperService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.http.HttpMessageConvertersAutoConfiguration;
import org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration;
import org.springframework.boot.autoconfigure.web.servlet.WebMvcAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = {
        DripperController.class,
        GlobalExceptionHandler.class,
        JacksonAutoConfiguration.class,
        HttpMessageConvertersAutoConfiguration.class,
        WebMvcAutoConfiguration.class
})
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
@DisplayName("DripperController 单元测试")
class DripperControllerTest {

    private static final Long USER_ID = 1L;

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private DripperService dripperService;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        setMockUserId(USER_ID);
    }

    private DripperVO buildVO() {
        return DripperVO.builder()
                .id(1L)
                .name("Hario V60")
                .material("陶瓷")
                .type("锥形")
                .brand("Hario")
                .price(new BigDecimal("128.00"))
                .purchaseDate(LocalDate.of(2026, 6, 1))
                .sortOrder(0)
                .remark("经典款")
                .createTime("2026-06-01")
                .updateTime("2026-06-10")
                .build();
    }

    // ==================== 分页列表 ====================

    @Nested
    @DisplayName("GET /api/v1/drippers")
    class ListDrippers {

        @Test
        @DisplayName("默认分页查询 → 200")
        void list_defaultParams_return200() throws Exception {
            Page<DripperVO> page = new Page<>(1, 10);
            page.setRecords(List.of(buildVO()));
            page.setTotal(1);
            when(dripperService.page(eq(USER_ID), any())).thenReturn(page);

            mockMvc.perform(get("/api/v1/drippers"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.total").value(1))
                    .andExpect(jsonPath("$.data.records[0].name").value("Hario V60"));

            verify(dripperService).page(eq(USER_ID), any());
        }
    }

    // ==================== 归档列表 ====================

    @Nested
    @DisplayName("GET /api/v1/drippers/archived")
    class ArchivedList {

        @Test
        @DisplayName("查询归档列表 → 200")
        void archivedList_defaultParams_return200() throws Exception {
            Page<DripperVO> page = new Page<>(1, 10);
            page.setRecords(List.of(buildVO()));
            page.setTotal(1);
            when(dripperService.archivedPage(eq(USER_ID), any())).thenReturn(page);

            mockMvc.perform(get("/api/v1/drippers/archived"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.total").value(1));

            verify(dripperService).archivedPage(eq(USER_ID), any());
        }
    }

    // ==================== 详情 ====================

    @Nested
    @DisplayName("GET /api/v1/drippers/{id}")
    class Detail {

        @Test
        @DisplayName("查看详情 → 200 + 返回滤杯信息")
        void detail_existingId_return200() throws Exception {
            DripperVO vo = buildVO();
            when(dripperService.findById(USER_ID, 1L)).thenReturn(vo);

            mockMvc.perform(get("/api/v1/drippers/1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.name").value("Hario V60"))
                    .andExpect(jsonPath("$.data.material").value("陶瓷"));
        }

        @Test
        @DisplayName("滤杯不存在 → 500 + 错误信息")
        void detail_notFound_return500() throws Exception {
            when(dripperService.findById(USER_ID, 999L))
                    .thenThrow(new BusinessException("滤杯不存在"));

            mockMvc.perform(get("/api/v1/drippers/999"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(500))
                    .andExpect(jsonPath("$.message").value("滤杯不存在"));
        }
    }

    // ==================== 新增 ====================

    @Nested
    @DisplayName("POST /api/v1/drippers")
    class Create {

        @Test
        @DisplayName("正常新增 → 200 + 返回创建结果")
        void create_validRequest_return200() throws Exception {
            DripperVO vo = buildVO();
            when(dripperService.create(eq(USER_ID), any())).thenReturn(vo);

            String body = """
                    {
                        "name": "Hario V60",
                        "material": "陶瓷",
                        "type": "锥形",
                        "brand": "Hario",
                        "price": 128.00,
                        "sortOrder": 0
                    }""";

            mockMvc.perform(post("/api/v1/drippers")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.name").value("Hario V60"));
        }

        @Test
        @DisplayName("名称为空 → 400 + 校验提示")
        void create_emptyName_return400() throws Exception {
            String body = """
                    {
                        "name": "",
                        "sortOrder": 0
                    }""";

            mockMvc.perform(post("/api/v1/drippers")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400))
                    .andExpect(jsonPath("$.message").value("name: 名称不能为空"));

            verify(dripperService, never()).create(anyLong(), any());
        }

        @Test
        @DisplayName("价格为负数 → 400 + 校验提示")
        void create_negativePrice_return400() throws Exception {
            String body = """
                    {
                        "name": "测试滤杯",
                        "price": -1.00,
                        "sortOrder": 0
                    }""";

            mockMvc.perform(post("/api/v1/drippers")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400))
                    .andExpect(jsonPath("$.message").value("price: 价格必须大于0"));
        }
    }

    // ==================== 编辑 ====================

    @Nested
    @DisplayName("PUT /api/v1/drippers/{id}")
    class Update {

        @Test
        @DisplayName("正常编辑 → 200 + 返回更新结果")
        void update_validRequest_return200() throws Exception {
            DripperVO vo = buildVO();
            when(dripperService.update(eq(USER_ID), eq(1L), any())).thenReturn(vo);

            String body = """
                    {
                        "name": "Hario V60 新版",
                        "material": "玻璃",
                        "type": "锥形",
                        "brand": "Hario",
                        "sortOrder": 1
                    }""";

            mockMvc.perform(put("/api/v1/drippers/1")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.material").value("陶瓷"));
        }

        @Test
        @DisplayName("编辑不存在的滤杯 → 500")
        void update_notFound_return500() throws Exception {
            when(dripperService.update(eq(USER_ID), eq(999L), any()))
                    .thenThrow(new BusinessException("滤杯不存在"));

            String body = """
                    {
                        "name": "测试",
                        "sortOrder": 0
                    }""";

            mockMvc.perform(put("/api/v1/drippers/999")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(500))
                    .andExpect(jsonPath("$.message").value("滤杯不存在"));
        }
    }

    // ==================== 删除 ====================

    @Nested
    @DisplayName("DELETE /api/v1/drippers/{id}")
    class Delete {

        @Test
        @DisplayName("正常删除 → 200")
        void delete_existingId_return200() throws Exception {
            mockMvc.perform(delete("/api/v1/drippers/1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            verify(dripperService).delete(USER_ID, 1L);
        }

        @Test
        @DisplayName("删除不存在的滤杯 → 500")
        void delete_notFound_return500() throws Exception {
            doThrow(new BusinessException("滤杯不存在"))
                    .when(dripperService).delete(USER_ID, 999L);

            mockMvc.perform(delete("/api/v1/drippers/999"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(500))
                    .andExpect(jsonPath("$.message").value("滤杯不存在"));
        }
    }

    // ==================== 归档 ====================

    @Nested
    @DisplayName("POST /api/v1/drippers/{id}/archive")
    class Archive {

        @Test
        @DisplayName("正常归档 → 200")
        void archive_validId_return200() throws Exception {
            mockMvc.perform(post("/api/v1/drippers/1/archive"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            verify(dripperService).archive(USER_ID, 1L);
        }
    }

    // ==================== 还原 ====================

    @Nested
    @DisplayName("POST /api/v1/drippers/{id}/restore")
    class Restore {

        @Test
        @DisplayName("正常还原 → 200")
        void restore_validId_return200() throws Exception {
            mockMvc.perform(post("/api/v1/drippers/1/restore"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            verify(dripperService).restore(USER_ID, 1L);
        }
    }

    // ==================== 排序 ====================

    @Nested
    @DisplayName("PUT /api/v1/drippers/{id}/sort")
    class Sort {

        @Test
        @DisplayName("正常调整排序 → 200")
        void updateSort_validRequest_return200() throws Exception {
            String body = """
                    {
                        "targetPosition": 2
                    }""";

            mockMvc.perform(put("/api/v1/drippers/1/sort")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            verify(dripperService).updateSort(eq(USER_ID), eq(1L), any());
        }

        @Test
        @DisplayName("目标位置为负数 → 400")
        void updateSort_negativePosition_return400() throws Exception {
            String body = """
                    {
                        "targetPosition": -1
                    }""";

            mockMvc.perform(put("/api/v1/drippers/1/sort")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400))
                    .andExpect(jsonPath("$.message").value("targetPosition: 目标位置不能为负数"));

            verify(dripperService, never()).updateSort(anyLong(), anyLong(), any());
        }
    }

    // ==================== helper ====================

    private void setMockUserId(Long userId) {
        Authentication auth = mock(Authentication.class);
        when(auth.getPrincipal()).thenReturn(userId);
        SecurityContext ctx = SecurityContextHolder.createEmptyContext();
        ctx.setAuthentication(auth);
        SecurityContextHolder.setContext(ctx);
    }
}
```

- [ ] **Step 2: 运行测试验证**

```bash
mvn test -Dtest=DripperControllerTest -q
```

预期：所有测试通过。

- [ ] **Step 3: 提交**

```bash
git add src/test/java/com/aloha/controller/DripperControllerTest.java
git commit -m "test: 添加 DripperControllerTest 单元测试"
```

---

### Task 10: 整体验证

**Files:**
- 无新文件

- [ ] **Step 1: 编译 + 运行全部测试**

```bash
mvn clean test -q
```

预期：BUILD SUCCESS，所有已有测试和新测试均通过。

- [ ] **Step 2: 检查有无遗漏**

确认以下清单：
- [ ] 9 个 API 端点全部实现
- [ ] Service 层无 Redis 依赖
- [ ] 写操作有 `@Transactional`
- [ ] 归档保护（`checkNotArchived`）
- [ ] 数据隔离（`getOwnedDripper` 校验 userId）
- [ ] 排序按 `sort_order ASC, create_time DESC`
- [ ] 无 `System.out.println()` / `e.printStackTrace()`
- [ ] 无 `var` / `Record`

- [ ] **Step 3: 提交**

```bash
# 如有任何遗漏修复，提交，否则跳过
git add -A && git diff --cached --stat
```
