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
