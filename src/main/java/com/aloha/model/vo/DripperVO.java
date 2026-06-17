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
