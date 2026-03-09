package com.linkpay.orderBase.controller;

import com.alibaba.cloud.nacos.discovery.NacosDiscoveryClient;
import com.linkpay.commonModule.constant.ResponseCode;
import com.linkpay.commonModule.result.ResultUtil;
import com.linkpay.orderBase.api.OrderApiDelegate;
import com.linkpay.orderBase.api.OrderGetApiDelegate;
import com.linkpay.orderBase.model.*;
import com.linkpay.orderBase.service.OrderService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

import java.util.Optional;
import javax.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.validator.HibernateValidator;
import org.hibernate.validator.HibernateValidatorConfiguration;
import org.hibernate.validator.cfg.ConstraintMapping;
import org.hibernate.validator.cfg.defs.NotEmptyDef;
import org.hibernate.validator.cfg.defs.NotNullDef;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.NativeWebRequest;

import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.web.reactive.function.client.WebClient;


@Service
@Slf4j
public class OrderApiControllerImpl implements OrderApiDelegate, OrderGetApiDelegate {

  @Autowired
  private NativeWebRequest nativeWebRequest;

  @Autowired
  OrderService orderService;

  @Override
  public Optional<NativeWebRequest> getRequest() {
    return OrderApiDelegate.super.getRequest();
  }

  @Override
  public ResponseEntity<OrderAddResponse> orderAdd(Order cardOrder) {
    return new ResponseEntity<>(orderService.orderAdd(cardOrder), HttpStatus.OK);
  }


  @Autowired
  public WebClient.Builder webClientBuilder;

  @Resource
  private NacosDiscoveryClient nacosDiscoveryClient;

  @Override
  public ResponseEntity<OrderApplyResponse> orderBuy(
      OrderApplyRequest cardOrderApplyRequest) {


    HibernateValidatorConfiguration configuration = Validation
        .byProvider(HibernateValidator.class)
        .configure();

    ConstraintMapping constraintMapping = configuration.createConstraintMapping();

    constraintMapping
        .type(OrderApplyRequest.class)
        .field("quantity").constraint(new NotEmptyDef())
        .field("userId").constraint(new NotNullDef())
        .field("userFirstName").constraint(new NotEmptyDef())
        .field("userLastName").constraint(new NotEmptyDef())
        .field("userGender").constraint(new NotNullDef())
        .field("shippingNationCode").constraint(new NotNullDef())
        .field("shippingPostalCode").constraint(new NotEmptyDef())
        .field("shippingAddress").constraint(new NotEmptyDef());

    Validator validator = configuration
        .addMapping(constraintMapping)
        .buildValidatorFactory()
        .getValidator();

    Set<ConstraintViolation<OrderApplyRequest>> constraintViolations = validator.validate(
        cardOrderApplyRequest);

    if (!constraintViolations.isEmpty()) {
      var message = constraintViolations.stream().map(e -> e.getPropertyPath() + e.getMessage())
          .collect(Collectors.joining(","));
      return new ResponseEntity<>(
          ResultUtil.error(
              new OrderApplyResponse(),
              ResponseCode.INVALID_PARAMETER,
              message),
          HttpStatus.OK);
    }

    return new ResponseEntity<>(orderService.orderBuy(cardOrderApplyRequest),
        HttpStatus.OK);
  }

  @Override
  public ResponseEntity<OrderCancelResponse> orderCancel(Long cardOrderId) {
    return new ResponseEntity<>(orderService.orderCancel(cardOrderId), HttpStatus.OK);
  }

  @Override
  public ResponseEntity<OrderGetResponse> orderGet(OrderQuery cardOrderQuery) {
    return new ResponseEntity<>(orderService.orderGet(cardOrderQuery), HttpStatus.OK);
  }

  @Override
  public ResponseEntity<OrderUpdateResponse> orderUpdate(Long cardOrderId,
      OrderUpdateRequest cardOrderUpdateRequest) {
    return new ResponseEntity<>(orderService.orderUpdate(cardOrderId, cardOrderUpdateRequest),
        HttpStatus.OK);
  }

  @Override
  public ResponseEntity<OrderPageResponse> orderPageGet(
      OrderPageRequest cardOrderPageRequest) {
    return new ResponseEntity<>(orderService.orderPage(cardOrderPageRequest),
        HttpStatus.OK);

  }

//  @Override
  public ResponseEntity<OrderLatestExpiredGetResponse> orderLatestExpiredGet(
      OrderLatestExpiredGetRequest cardOrderLatestExpiredGetRequest) {
    return new ResponseEntity<>(HttpStatus.NOT_IMPLEMENTED);

  }

  @Override
  public ResponseEntity<OrderRepayResponse> orderRepay(Long cardOrderId,
      OrderRepayRequest cardOrderRepayRequest) {
    return new ResponseEntity<>(orderService.orderRepay(cardOrderId, cardOrderRepayRequest),
        HttpStatus.OK);

  }
}