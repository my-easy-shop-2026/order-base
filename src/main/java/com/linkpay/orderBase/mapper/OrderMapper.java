package com.linkpay.orderBase.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.linkpay.orderBase.model.Order;
import org.apache.ibatis.annotations.Mapper;


@Mapper
public interface OrderMapper extends BaseMapper<Order> {}
