package com.aloha.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 咖啡豆响应对象。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CoffeeBeanVO {

    /** 主键 ID */
    private Long id;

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

    /** 处理法 */
    private String process;

    /** 豆种 */
    private String variety;

    /** 烘焙度 */
    private String roastLevel;

    /** 风味描述 */
    private String flavorNotes;

    /** 备注 */
    private String remark;

    /** 创建时间（yyyy-MM-dd） */
    private String createTime;

    /** 更新时间（yyyy-MM-dd） */
    private String updateTime;
}
