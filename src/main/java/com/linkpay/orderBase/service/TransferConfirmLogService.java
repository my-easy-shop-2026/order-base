package com.linkpay.orderBase.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.linkpay.orderBase.model.TransferConfirmLog;
import com.linkpay.orderBase.model.TransferConfirmLogAddResponse;

public interface TransferConfirmLogService extends IService<TransferConfirmLog> {
    TransferConfirmLogAddResponse transferConfirmLogAdd(TransferConfirmLog transferConfirmLog);
}
