package com.linkpay.orderBase.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.ObjectUtils;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.gson.Gson;
import com.linkpay.commonModule.constant.DatabaseLockType;
import com.linkpay.commonModule.constant.ResponseCode;
import com.linkpay.commonModule.constant.logistics.ShippingStatus;
import com.linkpay.commonModule.constant.order.PaymentStatus;
import com.linkpay.commonModule.constant.order.TransferStatus;
import com.linkpay.commonModule.exception.QueryEmptyOfWhereException;
import com.linkpay.commonModule.result.ResultUtil;
import com.linkpay.orderBase.common.config.ParameterConfig;
import com.linkpay.orderBase.mapper.TransferMapper;
import com.linkpay.orderBase.model.*;
import com.linkpay.orderBase.service.OrderService;
import com.linkpay.orderBase.service.TransferConfirmLogService;
import com.linkpay.orderBase.service.TransferService;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;


@Service
@Slf4j
public class TransferServiceImpl extends ServiceImpl<TransferMapper, Transfer> implements TransferService {

    @Autowired
    TransferConfirmLogService transferConfirmLogService;

    @Autowired
    @Lazy
    OrderService orderService;

    @Autowired
    ParameterConfig parameterConfig;


    private LambdaQueryWrapper<Transfer> getQueryWrapper(Transfer transfer, DatabaseLockType databaseLockType) {
        var queryWrapper = getQueryWrapper(transfer);
        if (DatabaseLockType.UPDATE_LOCK.equals(databaseLockType)) {
            queryWrapper.last("FOR UPDATE");
        }
        if (DatabaseLockType.SHARE_LOCK.equals(databaseLockType)) {
            queryWrapper.last("FOR SHARE");
        }
        return queryWrapper;
    }

    private LambdaQueryWrapper<Transfer> getQueryWrapper(Transfer transfer) {
        LambdaQueryWrapper<Transfer> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ObjectUtils.isNotEmpty(transfer.getId()), Transfer::getId, transfer.getId());
        queryWrapper.eq(ObjectUtils.isNotEmpty(transfer.getOrderNumber()), Transfer::getOrderNumber, transfer.getOrderNumber());
        queryWrapper.eq(ObjectUtils.isNotEmpty(transfer.getUserId()), Transfer::getUserId, transfer.getUserId());
        queryWrapper.eq(ObjectUtils.isNotEmpty(transfer.getCurrency()), Transfer::getCurrency, transfer.getCurrency());
        queryWrapper.eq(ObjectUtils.isNotEmpty(transfer.getTransferAmount()), Transfer::getTransferAmount, transfer.getTransferAmount());
        queryWrapper.eq(ObjectUtils.isNotEmpty(transfer.getDirection()), Transfer::getDirection, transfer.getDirection());
        queryWrapper.eq(ObjectUtils.isNotEmpty(transfer.getTransferStatus()), Transfer::getTransferStatus, transfer.getTransferStatus());

        queryWrapper.last("LIMIT " + parameterConfig.sqlLimitSize.toString());
        return queryWrapper;
    }

    private LambdaUpdateWrapper<Transfer> getUpdateWrapper(Transfer transfer) {
        LambdaUpdateWrapper<Transfer> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(ObjectUtils.isNotEmpty(transfer.getId()), Transfer::getId, transfer.getId());
        updateWrapper.eq(ObjectUtils.isNotEmpty(transfer.getOrderNumber()), Transfer::getOrderNumber, transfer.getOrderNumber());
        updateWrapper.eq(ObjectUtils.isNotEmpty(transfer.getUserId()), Transfer::getUserId, transfer.getUserId());
        updateWrapper.eq(ObjectUtils.isNotEmpty(transfer.getCurrency()), Transfer::getCurrency, transfer.getCurrency());
        updateWrapper.eq(ObjectUtils.isNotEmpty(transfer.getDirection()), Transfer::getDirection, transfer.getDirection());
        if (updateWrapper.isEmptyOfWhere()) {
            log.error("update query is empty of where: [{}]", transfer);
            throw new QueryEmptyOfWhereException();
        }
        return updateWrapper;
    }

    @Override
    public TransferAddResponse transferAdd(Transfer transfer) {

        var success = false;
        try {
            success = save(transfer);
        } catch(Exception e) {
            log.info("fail to add transfer, error: [{}]", e.getMessage(), e);
            return ResultUtil.error(
                    new TransferAddResponse(),
                    ResponseCode.DB_INSERT_ERROR
            );
        }

        if (!success) {
            return ResultUtil.error(
                    new TransferAddResponse(),
                    ResponseCode.DB_INSERT_ERROR
            );
        }

        return ResultUtil.success(
                        new TransferAddResponse()
                        .data(
                                new Id().id(transfer.getId())
                        )
        );
    }

    @Override
    public TransferGetResponse transferGet(Transfer transfer) {

        var queryResult = (List<Transfer>)null;
        try {
            queryResult = list(getQueryWrapper(transfer));
        } catch(Exception e) {
            log.info("fail to get transfer, error: [{}]", e.getMessage(), e);
            return ResultUtil.error(
                new TransferGetResponse(),
                ResponseCode.DB_QUERY_ERROR
            );
        }

        return ResultUtil.success(
                new TransferGetResponse()
                        .data(queryResult)
        );
    }

    @Override
    public TransferGetResponse transferGet(Transfer transfer, DatabaseLockType databaseLockType) {

        var queryResult = (List<Transfer>)null;
        try {
            queryResult = list(getQueryWrapper(transfer, databaseLockType));
        } catch(Exception e) {
            log.info("fail to get transfer, error: [{}]", e.getMessage(), e);
            return ResultUtil.error(
                new TransferGetResponse(),
                ResponseCode.DB_QUERY_ERROR
            );
        }
        if (queryResult == null) {
            return ResultUtil.success(new TransferGetResponse());
        }
        return ResultUtil.success(
                new TransferGetResponse()
                        .data(queryResult)
        );
    }

    @Override
    public TransferUpdateResponse transferUpdate(Long transferId, Transfer transfer) {
        transfer.setId(transferId);
        var success = false;
        try {
            success = update(transfer, getUpdateWrapper(transfer));
        } catch(Exception e) {
            log.info("fail to update transfer, error: [{}]", e.getMessage(), e);
            return ResultUtil.error(
                    new TransferUpdateResponse(),
                    ResponseCode.DB_UPDATE_ERROR
            );
        }

        if (!success) {
            return ResultUtil.error(
                    new TransferUpdateResponse(),
                    ResponseCode.DB_UPDATE_ERROR
            );
        }

        return ResultUtil.success(
                        new TransferUpdateResponse().data(transfer)
        );
    }

    @Override
    public TransferConfirmResponse transferConfirm(Long transferId, TransferConfirmRequest transferConfirmRequest) {

        log.info("received transfer confirm callback on transfer [{}]", transferId);

        var nowTime = OffsetDateTime.now();
        var transferConfirmLog = new TransferConfirmLog();

        var requestBody = transferConfirmRequest.getAdditionalProperties();
        if (requestBody.containsKey("companyOrderNo")) {
            transferConfirmLog.setCompanyOrderNo((String) requestBody.get("companyOrderNo"));
            requestBody.remove("companyOrderNo");
        }
        if (requestBody.containsKey("accumulativeTotalAmount")) {
            transferConfirmLog.setAccumulativeTotalAmount(BigDecimal.valueOf(Double.parseDouble((String) requestBody.get("accumulativeTotalAmount"))));
            requestBody.remove("accumulativeTotalAmount");
        }
        if (requestBody.containsKey("rechargeAccountTime")) {
            ZoneId defaultZone = ZoneId.systemDefault();

            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            LocalDateTime localDateTime = LocalDateTime.parse((String) requestBody.get("rechargeAccountTime"), formatter);

            ZoneOffset offset = defaultZone.getRules().getOffset(localDateTime);
            OffsetDateTime offsetDateTime = OffsetDateTime.of(localDateTime, offset);

            transferConfirmLog.setRechargeAccountTime(offsetDateTime);
            requestBody.remove("rechargeAccountTime");
        }
        if (requestBody.containsKey("rechargeActualAmount")) {
            transferConfirmLog.setRechargeActualAmount(BigDecimal.valueOf(Double.parseDouble((String)  requestBody.get("rechargeActualAmount"))));
            requestBody.remove("rechargeActualAmount");
        }
        if (requestBody.containsKey("rechargeActualCoin")) {
            transferConfirmLog.setRechargeActualCoin(Integer.parseInt((String) requestBody.get("rechargeActualCoin")));
            requestBody.remove("rechargeActualCoin");
        }
        if (requestBody.containsKey("rechargeAddress")) {
            transferConfirmLog.setRechargeAddress((String) requestBody.get("rechargeAddress"));
            requestBody.remove("rechargeAddress");
        }
        if (requestBody.containsKey("rechargeDetailOrderNo")) {
            transferConfirmLog.setRechargeDetailOrderNo((String) requestBody.get("rechargeDetailOrderNo"));
            requestBody.remove("rechargeDetailOrderNo");
        }
        if (requestBody.containsKey("fromAddress")) {
            transferConfirmLog.setFromAddress((String) requestBody.get("fromAddress"));
            requestBody.remove("fromAddress");
        }
        if (requestBody.containsKey("txHash")) {
            transferConfirmLog.setTxHash((String) requestBody.get("txHash"));
            requestBody.remove("txHash");
        }

        Gson gson = new Gson();
        var ext = gson.toJson(requestBody);
        transferConfirmLog.setExt(ext);

        var transferConfirmLogAddResult = transferConfirmLogService.transferConfirmLogAdd(transferConfirmLog);
        if (!transferConfirmLogAddResult.getSuccess() || transferConfirmLogAddResult.getData() == null) {
            log.info("fail to insert transfer confirm log, response: [{}]", transferConfirmLogAddResult);
            return ResultUtil.error(
                    new TransferConfirmResponse(),
                    ResponseCode.DB_INSERT_ERROR
            );
        }

        var transfer = new Transfer().id(transferId);
        var transferGetResult = transferGet(transfer, DatabaseLockType.UPDATE_LOCK);
        if (!transferGetResult.getSuccess()
            || transferGetResult.getData() == null
            || transferGetResult.getData().size() == 0) {
            log.info("fail to get card order from transferId [{}], response: [{}]", transferId, transferGetResult);
            return ResultUtil.error(
                new TransferConfirmResponse(),
                ResponseCode.DB_QUERY_ERROR
            );
        }
        transfer = transferGetResult.getData().get(0);

        var cardOrderQuery = new OrderQuery()
            .id(transfer.getCardOrderId())
            .transferId(transferId);
        var cardOrderGetResult = orderService.orderGet(cardOrderQuery, DatabaseLockType.UPDATE_LOCK);
        if (!cardOrderGetResult.getSuccess()
            || cardOrderGetResult.getData() == null) {
            log.info("fail to get card order from transferId [{}], response: [{}]", transferId, cardOrderGetResult);
            return ResultUtil.error(
                new TransferConfirmResponse(),
                ResponseCode.DB_QUERY_ERROR
            );
        }

        var transferUpdate = new Transfer();
        var cardOrderUpdate = new OrderUpdateRequest();
        if (transfer.getTransferAmount().compareTo(transferConfirmLog.getRechargeActualAmount()) == 0) {
            transferUpdate.setTransferStatus(TransferStatus.COMPLETED.ordinal());
            transferUpdate.setReceivedAmount(transferConfirmLog.getRechargeActualAmount());
            transferUpdate.setUpdatedAt(null);
            transferUpdate.confirmedAt(nowTime);

            cardOrderUpdate.setPaymentStatus(PaymentStatus.COMPLETED.ordinal());
            cardOrderUpdate.setShippingStatus(ShippingStatus.PENDING_SHIPMENT.ordinal());
            cardOrderUpdate.setReceivedAmount(transferConfirmLog.getRechargeActualAmount());
            cardOrderUpdate.setUpdatedAt(null);
            cardOrderUpdate.confirmedAt(nowTime);
        } else {
            log.info("transfer amount[{}] mismatch the received amount[{}].", transfer.getTransferAmount(), transferConfirmLog.getRechargeActualAmount());
            transferUpdate.setTransferStatus(TransferStatus.AMOUNT_MISMATCH.ordinal());
            transferUpdate.setReceivedAmount(transferConfirmLog.getRechargeActualAmount());
            transferUpdate.setUpdatedAt(null);

            cardOrderUpdate.setPaymentStatus(PaymentStatus.AMOUNT_MISMATCH.ordinal());
            cardOrderUpdate.setReceivedAmount(transferConfirmLog.getRechargeActualAmount());
            cardOrderUpdate.setUpdatedAt(null);
        }

        var transferUpdateResult = transferUpdate(transferId, transferUpdate);
        if (!transferUpdateResult.getSuccess()) {
            log.info("fail to update transfer [{}], response: [{}]", transfer, transferUpdateResult);
            return ResultUtil.error(
                new TransferConfirmResponse(),
                ResponseCode.DB_UPDATE_ERROR
            );
        }

        log.info("transfer updated successfully: [{}]", transferUpdateResult);

        if (cardOrderGetResult.getData().size() == 0) {
            log.warn("the card order [{}] of this transfer [{}] has create a new transfer.", transfer.getCardOrderId(), transferId);

            transferUpdate = new Transfer().transferStatus(TransferStatus.ORDER_MISMATCH.ordinal());
            transferUpdateResult = transferUpdate(transferId, transferUpdate);
            if (!transferUpdateResult.getSuccess()) {
                log.info("fail to update transfer [{}], response: [{}]", transfer, transferUpdateResult);
                return ResultUtil.error(
                    new TransferConfirmResponse(),
                    ResponseCode.DB_UPDATE_ERROR
                );
            }

            return ResultUtil.success(
                new TransferConfirmResponse()
            );
        }

        var cardOrder = cardOrderGetResult.getData().get(0);

        var cardOrderUpdateResult = orderService.orderUpdate(cardOrder.getId(), cardOrderUpdate);
        if (!cardOrderUpdateResult.getSuccess()) {
            log.info("fail to update card order [{}], response: [{}]", cardOrderUpdate.id(cardOrder.getId()), cardOrderUpdateResult);
            return ResultUtil.error(
                new TransferConfirmResponse(),
                ResponseCode.DB_UPDATE_ERROR
            );
        }

        log.info("complete transfer confirm callback on transfer [{}]", transferId);
        return ResultUtil.success(
                new TransferConfirmResponse()
        );
    }
}
