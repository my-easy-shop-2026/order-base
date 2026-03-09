package com.linkpay.orderBase.controller;

import com.linkpay.orderBase.api.TransferApiDelegate;
import com.linkpay.orderBase.api.TransferConfirmLogApiDelegate;
import com.linkpay.orderBase.model.*;
import io.seata.spring.annotation.GlobalTransactional;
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
public class TransferConfirmLogApiControllerImpl implements TransferConfirmLogApiDelegate {

  @Autowired
  private NativeWebRequest nativeWebRequest;

  @Override
  public ResponseEntity<TransferConfirmLogAddResponse> transferConfirmLogAdd(
      TransferConfirmLog transferConfirmLog) {
    return new ResponseEntity<>(HttpStatus.NOT_IMPLEMENTED);
  }

}