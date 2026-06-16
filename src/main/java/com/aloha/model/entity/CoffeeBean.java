package com.aloha.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 咖啡豆实体，映射 coffee_bean 表。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("coffee_bean")
public class CoffeeBean extends BaseEntity {

    /** 所属用户 ID */
    private Long userId;

    /** 名称 */
    private String name;

    /** 净含量（克） */
    private Integer netWeight;

    /** 价格（元） */
    private BigDecimal price;

    /** 烘豆商 */
    private String roaster;

    /** 庄园 */
    private String estate;

    /** 处理站 */
    private String station;

    /** 烘焙日期 */
    private LocalDate roastDate;

    /** 赏味期 */
    private LocalDate bestBefore;

    /** 1=单品豆, 0=拼配豆 */
    private Integer isSingleOrigin;

    /** 产地 */
    private String origin;

    /** 处理法（水洗/日晒/蜜处理/厌氧等） */
    private String process;

    /** 豆种 */
    private String variety;

    /** 烘焙度（浅烘/中烘/深烘等） */
    private String roastLevel;

    /** 风味描述 */
    private String flavorNotes;

    /** 备注 */
    private String remark;

    /** 1=已归档, 0=正常 */
    private Integer archived;
}
