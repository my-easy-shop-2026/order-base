package com.linkpay.orderBase.controller;

import com.linkpay.orderBase.api.TransferApiDelegate;
import com.linkpay.orderBase.api.TransferGetApiDelegate;
import com.linkpay.orderBase.model.*;
import com.linkpay.orderBase.service.TransferService;
import io.seata.spring.annotation.GlobalTransactional;

import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.NativeWebRequest;


@GlobalTransactional
@Transactional
@Service
@Slf4j
public class TransferApiControllerImpl implements TransferApiDelegate, TransferGetApiDelegate {

  @Autowired
  private NativeWebRequest nativeWebRequest;

  @Autowired
  TransferService transferService;

  @Override
  public Optional<NativeWebRequest> getRequest() {
    return TransferApiDelegate.super.getRequest();
  }

  @Override
  public ResponseEntity<TransferAddResponse> transferAdd(Transfer transfer) {
    return new ResponseEntity<>(HttpStatus.NOT_IMPLEMENTED);
  }

  @Override
  public ResponseEntity<TransferGetResponse> transferGet(Transfer transfer) {
    return new ResponseEntity<>(HttpStatus.NOT_IMPLEMENTED);
  }

  @Override
  public ResponseEntity<TransferUpdateResponse> transferUpdate(Long transferId, Transfer transfer) {
    return new ResponseEntity<>(HttpStatus.NOT_IMPLEMENTED);

  }

  @Override
  public ResponseEntity<TransferConfirmResponse> transferConfirm(Long transferId,
      TransferConfirmRequest transferConfirmRequest) {

    return new ResponseEntity<>(transferService.transferConfirm(transferId, transferConfirmRequest),
        HttpStatus.OK);

  }
}