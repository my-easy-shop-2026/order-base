package com.linkpay.orderBase.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.ObjectUtils;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.linkpay.commonModule.constant.ResponseCode;
import com.linkpay.commonModule.result.ResultUtil;
import com.linkpay.orderBase.mapper.TransferConfirmLogMapper;
import com.linkpay.orderBase.mapper.TransferMapper;
import com.linkpay.orderBase.model.*;
import com.linkpay.orderBase.service.TransferConfirmLogService;
import com.linkpay.orderBase.service.TransferService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;


@Service
@Slf4j
public class TransferConfirmLogServiceImpl extends ServiceImpl<TransferConfirmLogMapper, TransferConfirmLog> implements TransferConfirmLogService {

    @Override
    public TransferConfirmLogAddResponse transferConfirmLogAdd(TransferConfirmLog transferConfirmLog) {

        var success = false;
        try {
            success = save(transferConfirmLog);
        } catch(Exception e) {
            log.info("fail to add transfer, error: [{}]", e.getMessage(), e);
            return ResultUtil.error(
                    new TransferConfirmLogAddResponse(),
                    ResponseCode.DB_INSERT_ERROR
            );
        }

        if (!success) {
            return ResultUtil.error(
                    new TransferConfirmLogAddResponse(),
                    ResponseCode.DB_INSERT_ERROR
            );
        }

        return ResultUtil.success(
                new TransferConfirmLogAddResponse()
                        .data(
                                new Id().id(transferConfirmLog.getId())
                        )
        );
    }
}
