package com.linkpay.orderBase.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.linkpay.orderBase.model.Transfer;
import com.linkpay.orderBase.model.TransferConfirmLog;
import org.apache.ibatis.annotations.Mapper;


@Mapper
public interface TransferConfirmLogMapper extends BaseMapper<TransferConfirmLog> {}
