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
