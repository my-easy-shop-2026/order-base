package com.linkpay.orderBase.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.linkpay.commonModule.constant.DatabaseLockType;
import com.linkpay.orderBase.model.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

public interface TransferService extends IService<Transfer> {
    TransferAddResponse transferAdd(Transfer transfer);

    TransferGetResponse transferGet(Transfer transfer);

    TransferGetResponse transferGet(Transfer transfer, DatabaseLockType databaseLockType);

    TransferUpdateResponse transferUpdate(Long transferId, Transfer transfer);

    TransferConfirmResponse transferConfirm(Long transferId, TransferConfirmRequest transferConfirmRequest);
}
