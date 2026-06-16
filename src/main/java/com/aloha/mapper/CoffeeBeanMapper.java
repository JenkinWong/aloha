package com.aloha.mapper;

import com.aloha.model.entity.CoffeeBean;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.aloha.model.dto.CoffeeBeanPageQuery;
import org.apache.ibatis.annotations.Param;

public interface CoffeeBeanMapper extends BaseMapper<CoffeeBean> {

    Page<CoffeeBean> selectPageWithFilter(Page<CoffeeBean> page,
                                          @Param("userId") Long userId,
                                          @Param("query") CoffeeBeanPageQuery query);

    Page<CoffeeBean> selectArchivedPage(Page<CoffeeBean> page,
                                        @Param("userId") Long userId,
                                        @Param("query") CoffeeBeanPageQuery query);
}
