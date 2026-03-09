package com.linkpay.orderBase.service.impl;

import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.ObjectUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.linkpay.agencyBase.api.AgencyApi;
import com.linkpay.agencyBase.api.AgencyPlanApi;
import com.linkpay.agencyBase.model.AgencyGetResponse;
import com.linkpay.agencyBase.model.AgencyPlan;
import com.linkpay.agencyBase.model.AgencyPlanGetResponse;
import com.linkpay.agencyBase.model.AgencyPlanQuery;
import com.linkpay.agencyBase.model.AgencyQuery;
import com.linkpay.cardBase.api.SkuApi;
import com.linkpay.cardBase.model.SkuProduct;
import com.linkpay.commonModule.constant.DatabaseLockType;
import com.linkpay.commonModule.constant.ResponseCode;
import com.linkpay.commonModule.constant.agency.AgencyPlanStatus;
import com.linkpay.commonModule.constant.agency.AgencyStatus;
import com.linkpay.commonModule.constant.agency.RegistrationMethod;
import com.linkpay.commonModule.constant.logistics.ShippingStatus;
import com.linkpay.commonModule.constant.order.Direction;
import com.linkpay.commonModule.constant.order.PaymentStatus;
import com.linkpay.commonModule.constant.order.TransferStatus;
import com.linkpay.commonModule.exception.QueryEmptyOfWhereException;
import com.linkpay.commonModule.http.HttpUtil;
import com.linkpay.commonModule.result.ResultUtil;
import com.linkpay.logisticsBase.api.DeliveryFeeApi;
import com.linkpay.logisticsBase.model.DeliveryFeeGetRequest;
import com.linkpay.logisticsBase.model.DeliveryFeeGetResponse;
import com.linkpay.orderBase.common.config.ParameterConfig;
import com.linkpay.orderBase.common.exception.RollbackException;
import com.linkpay.orderBase.mapper.OrderMapper;
import com.linkpay.orderBase.model.Order;
import com.linkpay.orderBase.model.OrderAddResponse;
import com.linkpay.orderBase.model.OrderApplyRequest;
import com.linkpay.orderBase.model.OrderApplyResponse;
import com.linkpay.orderBase.model.OrderApplyResponseAllOfData;
import com.linkpay.orderBase.model.OrderCancelResponse;
import com.linkpay.orderBase.model.OrderGetResponse;
import com.linkpay.orderBase.model.OrderLatestExpiredGetRequest;
import com.linkpay.orderBase.model.OrderLatestExpiredGetResponse;
import com.linkpay.orderBase.model.OrderPageRequest;
import com.linkpay.orderBase.model.OrderPageResponse;
import com.linkpay.orderBase.model.OrderPageResponseAllOfData;
import com.linkpay.orderBase.model.OrderQuery;
import com.linkpay.orderBase.model.OrderRepayRequest;
import com.linkpay.orderBase.model.OrderRepayResponse;
import com.linkpay.orderBase.model.OrderUpdateRequest;
import com.linkpay.orderBase.model.OrderUpdateResponse;
import com.linkpay.orderBase.model.Id;
import com.linkpay.orderBase.model.Transfer;
import com.linkpay.orderBase.service.OrderService;
import com.linkpay.orderBase.service.TransferService;
import com.linkpay.orderBase.util.chippayUtil.ChippayUtil;
import com.linkpay.userBase.api.UserAgencyApi;
import com.linkpay.userBase.api.UserApi;
import com.linkpay.userBase.api.UserCardOrderApi;
import com.linkpay.userBase.api.UserPlatformApi;
import com.linkpay.userBase.model.*;
import io.seata.spring.annotation.GlobalTransactional;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.RandomStringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


@GlobalTransactional
@Transactional
@Service
@Slf4j
public class OrderServiceImpl extends ServiceImpl<OrderMapper, Order> implements
    OrderService {

  @Autowired
  HttpUtil httpUtil;

  @Autowired
  TransferService transferService;

  @Autowired
  AgencyPlanApi agencyPlanApi;

  @Autowired
  AgencyApi agencyApi;

  @Autowired
  UserAgencyApi userAgencyApi;

  @Autowired
  UserPlatformApi userPlatformApi;

  @Autowired
  UserCardOrderApi userOrderApi;

  @Autowired
  UserApi userApi;

  @Autowired
  SkuApi cardProductApi;

  @Autowired
  DeliveryFeeApi deliveryFeeApi;

  @Autowired
  ParameterConfig parameterConfig;

  @Autowired
  ChippayUtil chippayUtil;

  @Value("${chippay.deposit.url}")
  private String depositUrl;

  @Value("${chippay.deposit.companyId}")
  private String depositCompanyId;

  @Value("${chippay.deposit.callbackUrl}")
  private String depositCallbackUrl;

  @Value("${chippay.deposit.goodsName}")
  private String depositGoodsName;

  @Value("${chippay.deposit.coin}")
  private String depositCoin;

  @Value("${chippay.deposit.key}")
  private String depositKey;

  @Value("${chippay.deposit.algorithm.key}")
  private String depositAlgorithmKey;

  @Value("${chippay.deposit.algorithm.signature}")
  private String depositAlgorithmSignature;

  @Value("${linkpay.orderNumberPrefix}")
  private String orderNumberPrefix;

  @Value("${linkpay.transferPrefix}")
  private String transferPrefix;

  @Value("${linkpay.orderNumberPattern:yyyyMMddhhmmssSSS}")
  private String orderNumberPattern;


  private LambdaQueryWrapper<Order> getQueryWrapper(OrderQuery orderQuery) {
    return getQueryWrapper(orderQuery, true);
  }

  private LambdaQueryWrapper<Order> getQueryWrapper(OrderQuery orderQuery,
      DatabaseLockType databaseLockType) {
    var queryWrapper = getQueryWrapper(orderQuery, false);
    if (DatabaseLockType.UPDATE_LOCK.equals(databaseLockType)) {
      queryWrapper.last("FOR UPDATE");
    }
    if (DatabaseLockType.SHARE_LOCK.equals(databaseLockType)) {
      queryWrapper.last("FOR SHARE");
    }
    return queryWrapper;
  }

  private LambdaQueryWrapper<Order> getQueryWrapper(OrderQuery orderQuery, boolean withLimit) {
    LambdaQueryWrapper<Order> queryWrapper = new LambdaQueryWrapper<>();
    queryWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getId()), Order::getId, orderQuery.getId());
    queryWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getUserId()), Order::getUserId, orderQuery.getUserId());
    queryWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getUserFirstName()), Order::getUserFirstName, orderQuery.getUserFirstName());
    queryWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getUserLastName()), Order::getUserLastName, orderQuery.getUserLastName());
    queryWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getUserFullName()), Order::getUserFullName, orderQuery.getUserFullName());
    queryWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getUserGender()), Order::getUserGender, orderQuery.getUserGender());
    queryWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getUserNationCode()), Order::getUserNationCode, orderQuery.getUserNationCode());
    queryWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getUserCountryCode()), Order::getUserCountryCode, orderQuery.getUserCountryCode());
    queryWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getUserNationalPhoneNumber()), Order::getUserNationalPhoneNumber, orderQuery.getUserNationalPhoneNumber());
    queryWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getOrderNumber()), Order::getOrderNumber, orderQuery.getOrderNumber());
    queryWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getTransferId()), Order::getTransferId, orderQuery.getTransferId());;
    queryWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getTransferOrderNumber()), Order::getTransferOrderNumber, orderQuery.getTransferOrderNumber());
    queryWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getProductId()), Order::getProductId, orderQuery.getProductId());
    queryWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getCryptocurrency()), Order::getCryptocurrency, orderQuery.getCryptocurrency());
    queryWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getCurrency()), Order::getCurrency, orderQuery.getCurrency());
    queryWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getPlatformId()), Order::getPlatformId, orderQuery.getPlatformId());
    queryWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getPlatformName()), Order::getPlatformName, orderQuery.getPlatformName());
    queryWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getPlatformRegistrationMethod()), Order::getPlatformRegistrationMethod, orderQuery.getPlatformRegistrationMethod());
    queryWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getCountryCodeFromPlatform()), Order::getCountryCodeFromPlatform, orderQuery.getCountryCodeFromPlatform());
    queryWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getNationalPhoneNumberFromPlatform()), Order::getNationalPhoneNumberFromPlatform, orderQuery.getNationalPhoneNumberFromPlatform());
    queryWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getEmailFromPlatform()), Order::getEmailFromPlatform, orderQuery.getEmailFromPlatform());
    queryWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getAgencyId()), Order::getAgencyId, orderQuery.getAgencyId());
    queryWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getAgencyPlanId()), Order::getAgencyPlanId, orderQuery.getAgencyPlanId());
    queryWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getAgencyName()), Order::getAgencyName, orderQuery.getAgencyName());
    queryWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getReferralCode()), Order::getReferralCode, orderQuery.getReferralCode());
    queryWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getShippingCity()), Order::getShippingCity, orderQuery.getShippingCity());
    queryWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getShippingNationCode()), Order::getShippingNationCode, orderQuery.getShippingNationCode());
    queryWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getShippingPostalCode()), Order::getShippingPostalCode, orderQuery.getShippingPostalCode());
    queryWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getShippingAddress()), Order::getShippingAddress, orderQuery.getShippingAddress());
    queryWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getShippingFirstName()), Order::getShippingFirstName, orderQuery.getShippingFirstName());
    queryWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getShippingLastName()), Order::getShippingLastName, orderQuery.getShippingLastName());
    queryWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getShippingCountryCode()), Order::getShippingCountryCode, orderQuery.getShippingCountryCode());
    queryWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getShippingNationalPhoneNumber()), Order::getShippingNationalPhoneNumber, orderQuery.getShippingNationalPhoneNumber());
    queryWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getShippingStatus()), Order::getShippingStatus, orderQuery.getShippingStatus());
    queryWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getShipmentId()), Order::getShipmentId, orderQuery.getShipmentId());
    queryWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getShippingOrderNumber()), Order::getShippingOrderNumber, orderQuery.getShippingOrderNumber());
    queryWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getShippingVendor()), Order::getShippingVendor, orderQuery.getShippingVendor());
    queryWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getPaymentStatus()), Order::getPaymentStatus, orderQuery.getPaymentStatus());
    queryWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getCardId()), Order::getCardId, orderQuery.getCardId());
    queryWrapper.gt(ObjectUtils.isNotEmpty(orderQuery.getCreatedAtFrom()), Order::getCreatedAt, orderQuery.getCreatedAtFrom());
    queryWrapper.le(ObjectUtils.isNotEmpty(orderQuery.getCreatedAtTo()), Order::getCreatedAt, orderQuery.getCreatedAtTo());
    queryWrapper.gt(ObjectUtils.isNotEmpty(orderQuery.getUpdatedAtFrom()), Order::getUpdatedAt, orderQuery.getUpdatedAtFrom());
    queryWrapper.le(ObjectUtils.isNotEmpty(orderQuery.getUpdatedAtTo()), Order::getUpdatedAt, orderQuery.getUpdatedAtTo());
    queryWrapper.gt(ObjectUtils.isNotEmpty(orderQuery.getPaymentDueAtFrom()), Order::getPaymentDueAt, orderQuery.getPaymentDueAtFrom());
    queryWrapper.le(ObjectUtils.isNotEmpty(orderQuery.getPaymentDueAtTo()), Order::getPaymentDueAt, orderQuery.getPaymentDueAtTo());
    queryWrapper.gt(ObjectUtils.isNotEmpty(orderQuery.getShippedAtFrom()), Order::getShippedAt, orderQuery.getShippedAtFrom());
    queryWrapper.le(ObjectUtils.isNotEmpty(orderQuery.getShippedAtTo()), Order::getShippedAt, orderQuery.getShippedAtTo());
    if (withLimit) {
      queryWrapper.last("LIMIT " + parameterConfig.sqlLimitSize.toString());
    }
    return queryWrapper;
  }

  private LambdaUpdateWrapper<Order> getUpdateWrapper(OrderQuery orderQuery) {
    LambdaUpdateWrapper<Order> updateWrapper = new LambdaUpdateWrapper<>();
    updateWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getId()), Order::getId, orderQuery.getId());
    updateWrapper.eq(ObjectUtils.isNotEmpty(orderQuery.getOrderNumber()), Order::getOrderNumber, orderQuery.getOrderNumber());
    if (updateWrapper.isEmptyOfWhere()) {
      log.error("update query is empty of where: [{}]", orderQuery);
      throw new QueryEmptyOfWhereException();
    }
    return updateWrapper;
  }

  @Override
  public OrderAddResponse orderAdd(Order order) {

    var success = false;
    try {
      success = save(order);
    } catch (Exception e) {
      log.info("fail to add card order, error: [{}]", e.getMessage(), e);
      return ResultUtil.error(
          new OrderAddResponse(),
          ResponseCode.DB_INSERT_ERROR
      );
    }

    if (!success) {
      return ResultUtil.error(
          new OrderAddResponse(),
          ResponseCode.DB_INSERT_ERROR
      );
    }

    return ResultUtil.success(
        new OrderAddResponse().data(
            new Id().id(order.getId())
        )
    );
  }

  @Override
  public OrderApplyResponse orderBuy(OrderApplyRequest orderApplyRequest) {
    log.debug("application of order starts.");

    //region 資料修正
    if ("".equals(orderApplyRequest.getEmailFromPlatform())) {
      orderApplyRequest.setEmailFromPlatform(null);
    }

    if ("".equals(orderApplyRequest.getNationalPhoneNumberFromPlatform())) {
      orderApplyRequest.setNationalPhoneNumberFromPlatform(null);
    }

    if ("".equals(orderApplyRequest.getUserNationalPhoneNumber())) {
      orderApplyRequest.setUserNationalPhoneNumber(null);
    }

    if ("".equals(orderApplyRequest.getReferralCode())) {
      orderApplyRequest.setReferralCode(null);
    }
    //endregion

    //region 檢查推薦碼
    log.debug("check referral code");
    var agencyPlan = new AgencyPlan();
    var discount = BigDecimal.ZERO;
    if (ObjectUtils.isNotEmpty(orderApplyRequest.getReferralCode())) {
      var agencyPlanGetResult = (ResponseEntity<AgencyPlanGetResponse>)null;
      try {
        agencyPlanGetResult = agencyPlanApi.agencyPlanGet(
            new AgencyPlanQuery().referralCode(orderApplyRequest.getReferralCode())
        );
      } catch(Exception e) {
        log.warn("fail to request agency-base.agencyPlanGet. error: [{}]", e.getMessage(), e);
        return ResultUtil.error(
            new OrderApplyResponse(),
            ResponseCode.INTERNAL_REQUEST_ERROR
        );
      }

      if (!agencyPlanGetResult.getStatusCode().is2xxSuccessful()) {
        log.warn("fail to request agency-base.agencyPlanGet. response: [{}]", agencyPlanGetResult);
        return ResultUtil.error(
            new OrderApplyResponse(),
            ResponseCode.INTERNAL_REQUEST_ERROR
        );
      }

      if (!agencyPlanGetResult.getBody().getSuccess()
          || agencyPlanGetResult.getBody().getData() == null
          || agencyPlanGetResult.getBody().getData().size() == 0) {
        return ResultUtil.error(
            new OrderApplyResponse(),
            ResponseCode.NO_SUCH_REFERRAL_CODE
        );
      }
      agencyPlan = agencyPlanGetResult.getBody().getData().get(0);
      discount = agencyPlan.getDiscount();

      if (agencyPlan.getRegistrationMethod() == RegistrationMethod.PHONE.ordinal()) {
        if (ObjectUtil.isEmpty(orderApplyRequest.getCountryCodeFromPlatform()) ||
            ObjectUtil.isEmpty(orderApplyRequest.getNationalPhoneNumberFromPlatform())) {
          return ResultUtil.error(
              new OrderApplyResponse(),
              ResponseCode.NO_AGENCY_REGISTRATION_INFORMATION
          );
        }
      }
      if (agencyPlan.getRegistrationMethod() == RegistrationMethod.EMAIL.ordinal()) {
        if (ObjectUtil.isEmpty(orderApplyRequest.getEmailFromPlatform())) {
          return ResultUtil.error(
              new OrderApplyResponse(),
              ResponseCode.NO_AGENCY_REGISTRATION_INFORMATION
          );
        }
      }

      if (!agencyPlan.getPlanStatus().equals(AgencyPlanStatus.ENABLED.ordinal())) {
        return ResultUtil.error(
            new OrderApplyResponse(),
            ResponseCode.AGENCY_PLAN_NOT_ENABLED
        );
      }

      var agencyGetResult = (ResponseEntity<AgencyGetResponse>)null;
      try {
        agencyGetResult = agencyApi.agencyGet(
            new AgencyQuery().id(agencyPlan.getAgencyId())
        );
      } catch(Exception e) {
        log.warn("fail to request agency-base.agencyGet. error: [{}]", e.getMessage(), e);
        return ResultUtil.error(
            new OrderApplyResponse(),
            ResponseCode.INTERNAL_REQUEST_ERROR
        );
      }

      if (!agencyGetResult.getStatusCode().is2xxSuccessful()) {
        log.warn("fail to request agency-base.agencyGet. response: [{}]", agencyGetResult);
        return ResultUtil.error(
            new OrderApplyResponse(),
            ResponseCode.INTERNAL_REQUEST_ERROR
        );
      }

      if (!agencyGetResult.getBody().getSuccess()
          || agencyGetResult.getBody().getData() == null
          || agencyGetResult.getBody().getData().size() == 0) {
        return ResultUtil.error(
            new OrderApplyResponse(),
            ResponseCode.NO_SUCH_AGENCY
        );
      }

      var agency = agencyGetResult.getBody().getData().get(0);

      if (!agency.getAgencyStatus().equals(AgencyStatus.ENABLED.ordinal())) {
        return ResultUtil.error(
            new OrderApplyResponse(),
            ResponseCode.AGENCY_NOT_ENABLED
        );
      }
    }
    //endregion

    //region 檢查產品
    log.debug("check product");
    var cardProductGetResult = cardProductApi.skuGet(
        new SkuProduct().id(orderApplyRequest.getCardProductId())
    );
    if (!cardProductGetResult.getStatusCode().is2xxSuccessful()) {
      return ResultUtil.error(
          new OrderApplyResponse(),
          ResponseCode.INTERNAL_REQUEST_ERROR
      );
    }
    if (!cardProductGetResult.getBody().getSuccess()
        || cardProductGetResult.getBody().getData() == null
        || cardProductGetResult.getBody().getData().size() == 0) {
      return ResultUtil.error(
          new OrderApplyResponse(),
          ResponseCode.NO_SUCH_CARD_PRODUCT
      );
    }
    var cardProduct = cardProductGetResult.getBody().getData().get(0);
    log.info("user [{}] applying card product [{}]", orderApplyRequest.getUserId(), cardProduct);

    //endregion

    //region 檢查重複申請
    log.info("check duplication");
    var orderGetResult = orderGet(
        new OrderQuery()
            .userId(orderApplyRequest.getUserId())
            .productId(orderApplyRequest.getCardProductId())
    );
    if (orderGetResult.getData() != null
        && orderGetResult.getData().size() > 0) {
      log.info("user [{}] has duplicate card product: [{}]", orderApplyRequest.getUserId(), orderGetResult.getData());
      return ResultUtil.error(
          new OrderApplyResponse(),
          ResponseCode.DUPLICATE_ORDER_FOR_THIS_CARD_PRODUCT
      );
    }
    //endregion

    //region 用戶資料更新與檢查
    log.debug("check user");
    var userGetResult = (ResponseEntity<UserGetResponse>) null;
    try {
      userGetResult = userApi.userGet(
              new UserQuery()
                      .id(orderApplyRequest.getUserId())
      );
    } catch (Exception e) {
      log.warn("fail to request user-base.userGet. error: [{}]", e.getMessage(), e);
      return ResultUtil.error(
              new OrderApplyResponse(),
              ResponseCode.INTERNAL_REQUEST_ERROR
      );
    }

    if (userGetResult.getBody() == null
            || !userGetResult.getBody().getSuccess()) {
      log.warn("fail to request user-base.userGet. response: [{}]", userGetResult);
      return ResultUtil.error(
              new OrderApplyResponse(),
              ResponseCode.INTERNAL_REQUEST_ERROR
      );
    }

    if (userGetResult.getBody().getData() == null
            || userGetResult.getBody().getData().size() == 0) {
      return ResultUtil.error(
              new OrderApplyResponse(),
              ResponseCode.NO_PERMISSION
      );
    }

    var user = userGetResult.getBody().getData().get(0);

    if (orderApplyRequest.getUserCountryCode() != null && orderApplyRequest.getUserNationalPhoneNumber() != null) {

      var userUpdate = new UserUpdateRequest();
      var needUpdate = false;
      if ((user.getFirstName() != null && !user.getFirstName().equals(orderApplyRequest.getUserFirstName()))
          || (user.getLastName() != null && !user.getLastName().equals(orderApplyRequest.getUserLastName()))
          || (user.getGender() != null && !user.getGender().equals(orderApplyRequest.getUserGender()))
          || (user.getNationCode() != null && !user.getNationCode().equals(orderApplyRequest.getUserNationCode()))
          || (user.getCountryCode() != null && !user.getCountryCode().equals(orderApplyRequest.getUserCountryCode()))
          || (user.getNationalPhoneNumber() != null && !user.getNationalPhoneNumber().equals(orderApplyRequest.getUserNationalPhoneNumber()))
      ) {
        return ResultUtil.error(
            new OrderApplyResponse(),
            ResponseCode.CARD_ORDER_USER_DATA_MISMATCH
        );
      }

      if (user.getFirstName() == null && orderApplyRequest.getUserFirstName() != null) {
        userUpdate.setFirstName(orderApplyRequest.getUserFirstName());
        userUpdate.setFullName(orderApplyRequest.getUserFirstName() + user.getLastName());
        userUpdate.setFullNameReverse(new StringBuilder(orderApplyRequest.getUserFirstName() + user.getLastName()).reverse().toString());
        userUpdate.setFullNameWestern((user.getLastName() + " " + orderApplyRequest.getUserFirstName()).toUpperCase());
        userUpdate.setFullNameWesternReverse(new StringBuilder(user.getLastName() + " " + orderApplyRequest.getUserFirstName()).reverse().toString().toUpperCase());
        needUpdate = true;
      }

      if (user.getLastName() == null && orderApplyRequest.getUserLastName() != null) {
        userUpdate.setLastName(orderApplyRequest.getUserLastName());
        userUpdate.setFullName(user.getFirstName() + orderApplyRequest.getUserLastName());
        userUpdate.setFullNameReverse(new StringBuilder(user.getFirstName() + orderApplyRequest.getUserLastName()).reverse().toString());
        userUpdate.setFullNameWestern((orderApplyRequest.getUserLastName() + " " + user.getFirstName()).toUpperCase());
        userUpdate.setFullNameWesternReverse(new StringBuilder(orderApplyRequest.getUserLastName() + " " + user.getFirstName()).reverse().toString().toUpperCase());
        needUpdate = true;
      }

      if (user.getFirstName() == null && orderApplyRequest.getUserFirstName() != null
      && user.getLastName() == null && orderApplyRequest.getUserLastName() != null) {
        userUpdate.setFullName(orderApplyRequest.getUserFirstName() + orderApplyRequest.getUserLastName());
        userUpdate.setFullNameReverse(new StringBuilder(orderApplyRequest.getUserFirstName() + orderApplyRequest.getUserLastName()).toString());
        userUpdate.setFullNameWestern((orderApplyRequest.getUserLastName() + " " + orderApplyRequest.getUserFirstName()).toUpperCase());
        userUpdate.setFullNameWesternReverse(new StringBuilder(orderApplyRequest.getUserLastName() + " " + orderApplyRequest.getUserFirstName()).reverse().toString().toUpperCase());
      }

      if (user.getGender() == null && orderApplyRequest.getUserGender() != null) {
        userUpdate.setGender(orderApplyRequest.getUserGender());
        needUpdate = true;
      }

      if (user.getNationCode() == null && orderApplyRequest.getUserNationCode() != null) {
        userUpdate.setNationCode(orderApplyRequest.getUserNationCode());
        needUpdate = true;
      }

      if (user.getCountryCode() == null && orderApplyRequest.getUserCountryCode() != null) {
        userUpdate.setCountryCode(orderApplyRequest.getUserCountryCode());
        needUpdate = true;
      }

      if (user.getNationalPhoneNumber() == null && orderApplyRequest.getUserNationalPhoneNumber() != null) {
        userUpdate.setNationalPhoneNumber(orderApplyRequest.getUserNationalPhoneNumber());
        needUpdate = true;
      }

      if (needUpdate) {
        var userUpdateResult = (ResponseEntity<UserUpdateResponse>) null;
        try {
          userUpdateResult = userApi.userUpdate(
              orderApplyRequest.getUserId(),
              userUpdate
          );
        } catch (Exception e) {
          log.warn("fail to request user-base.userUpdate. error: [{}]", e.getMessage(), e);
          return ResultUtil.error(
              new OrderApplyResponse(),
              ResponseCode.INTERNAL_REQUEST_ERROR
          );
        }

        if (!userUpdateResult.getStatusCode().is2xxSuccessful()
            || userUpdateResult.getBody() == null
            || !userUpdateResult.getBody().getSuccess()) {
          log.warn("fail to request user-base.userUpdate. response: [{}]",
              userUpdateResult);
          return ResultUtil.error(
              new OrderApplyResponse(),
              ResponseCode.INTERNAL_REQUEST_ERROR
          );
        }

        BeanUtils.copyProperties(userUpdate, user);
      }
    }



    //endregion

    //region 檢查用戶的代理平台帳號
    log.debug("check platform");
    var userPlatform = new UserPlatform();
    var userAgency = new UserAgency();

    if (ObjectUtils.isNotEmpty(orderApplyRequest.getReferralCode())) {
      // 1. 檢查user-platform relation
      var userPlatformGetResult = (ResponseEntity<UserPlatformGetResponse>) null;
      try {
        userPlatformGetResult = userPlatformApi.userPlatformGet(
            new UserPlatformQuery()
                .userId(orderApplyRequest.getUserId())
                .platformId(agencyPlan.getPlatformId())
        );
      } catch (Exception e) {
        log.warn("fail to request user-base.userPlatformGet. error: [{}]", e.getMessage(), e);
        return ResultUtil.error(
            new OrderApplyResponse(),
            ResponseCode.INTERNAL_REQUEST_ERROR
        );
      }

      if (!userPlatformGetResult.getStatusCode().is2xxSuccessful()
          || userPlatformGetResult.getBody() == null
          || !userPlatformGetResult.getBody().getSuccess()) {
        log.warn("fail to request user-base.userPlatformGet. response: [{}]",
            userPlatformGetResult);
        return ResultUtil.error(
            new OrderApplyResponse(),
            ResponseCode.INTERNAL_REQUEST_ERROR
        );
      }

      if (userPlatformGetResult.getBody().getData() != null
          && userPlatformGetResult.getBody().getData().size() > 0) {
        userPlatform = userPlatformGetResult.getBody().getData().get(0);
      } else {

        var userPlatformAddResult = (ResponseEntity<UserPlatformAddResponse>) null;

        try {
          userPlatformAddResult = userPlatformApi.userPlatformAdd(
              new UserPlatform()
                  .userId(orderApplyRequest.getUserId())
                  .platformId(agencyPlan.getPlatformId())
                  .emailFromPlatform(orderApplyRequest.getEmailFromPlatform())
                  .countryCodeFromPlatform(orderApplyRequest.getCountryCodeFromPlatform())
                  .nationalPhoneNumberFromPlatform(
                      orderApplyRequest.getNationalPhoneNumberFromPlatform())
          );
        } catch (Exception e) {
          log.warn("fail to request user-base.userPlatformAdd. error: [{}]", e.getMessage(), e);
          return ResultUtil.error(
              new OrderApplyResponse(),
              ResponseCode.INTERNAL_REQUEST_ERROR
          );
        }

        if (!userPlatformAddResult.getStatusCode().is2xxSuccessful()
            || userPlatformAddResult.getBody() == null
            || !userPlatformAddResult.getBody().getSuccess()
            || userPlatformAddResult.getBody().getData() == null
            || userPlatformAddResult.getBody().getData().getId() == null) {
          log.warn("fail to request user-base.userPlatformAdd. response: [{}]",
              userPlatformAddResult);
          return ResultUtil.error(
              new OrderApplyResponse(),
              ResponseCode.INTERNAL_REQUEST_ERROR
          );
        }

        userPlatform = new UserPlatform()
            .id(userPlatformAddResult.getBody().getData().getId())
            .userId(orderApplyRequest.getUserId())
            .platformId(agencyPlan.getPlatformId());
      }

      log.debug("get user platform: [{}]", userPlatform);

      // 2. 檢查user-agency relation
      var userAgencyGetResult = (ResponseEntity<UserAgencyGetResponse>) null;
      try {
        userAgencyGetResult = userAgencyApi.userAgencyGet(
            new UserAgencyQuery()
                .userId(orderApplyRequest.getUserId())
                .agencyId(agencyPlan.getAgencyId())
        );
      } catch (Exception e) {
        log.warn("fail to request user-base.userAgencyGet. error: [{}]", e.getMessage(), e);
        return ResultUtil.error(
            new OrderApplyResponse(),
            ResponseCode.INTERNAL_REQUEST_ERROR
        );
      }

      if (!userAgencyGetResult.getStatusCode().is2xxSuccessful()
          || userAgencyGetResult.getBody() == null
          || !userAgencyGetResult.getBody().getSuccess()) {
        log.warn("fail to request user-base.userAgencyGet. response: [{}]", userAgencyGetResult);
        return ResultUtil.error(
            new OrderApplyResponse(),
            ResponseCode.INTERNAL_REQUEST_ERROR
        );
      }

      if (userAgencyGetResult.getBody().getData() != null
          && userAgencyGetResult.getBody().getData().size() > 0) {
        userAgency = userAgencyGetResult.getBody().getData().get(0);
        if (!userAgency.getPlatformId().equals(agencyPlan.getPlatformId())) {
          log.error("malformed data: userAgency [{}] and agencyPlan [{}]", userAgency, agencyPlan);
          return ResultUtil.error(
              new OrderApplyResponse(),
              ResponseCode.MALFORMED_EXISTED_DATA_ERROR
          );
        }
      } else {

        var userAgencyAddResult = (ResponseEntity<UserAgencyAddResponse>) null;

        try {
          userAgencyAddResult = userAgencyApi.userAgencyAdd(
              new UserAgency()
                  .userId(orderApplyRequest.getUserId())
                  .platformId(agencyPlan.getPlatformId())
                  .agencyId(agencyPlan.getAgencyId())
                  .userPlatformId(userPlatform.getId())
                  .emailFromPlatform(orderApplyRequest.getEmailFromPlatform())
                  .countryCodeFromPlatform(orderApplyRequest.getCountryCodeFromPlatform())
                  .nationalPhoneNumberFromPlatform(
                      orderApplyRequest.getNationalPhoneNumberFromPlatform())
          );
        } catch (Exception e) {
          log.warn("fail to request user-base.userAgencyAdd. error: [{}]", e.getMessage(), e);
          return ResultUtil.error(
              new OrderApplyResponse(),
              ResponseCode.INTERNAL_REQUEST_ERROR
          );
        }

        if (!userAgencyAddResult.getStatusCode().is2xxSuccessful()
            || userAgencyAddResult.getBody() == null
            || !userAgencyAddResult.getBody().getSuccess()
            || userAgencyAddResult.getBody().getData() == null
            || userAgencyAddResult.getBody().getData().getId() == null) {
          log.warn("fail to request user-base.userAgencyAdd. response: [{}]", userAgencyAddResult);
          return ResultUtil.error(
              new OrderApplyResponse(),
              ResponseCode.INTERNAL_REQUEST_ERROR
          );
        }

        userAgency = new UserAgency()
            .id(userAgencyAddResult.getBody().getData().getId())
            .userId(orderApplyRequest.getUserId())
            .platformId(agencyPlan.getPlatformId())
            .userPlatformId(userPlatform.getId());
      }

      log.debug("get user agency: [{}]", userAgency);
    }
    //endregion

    //region 取得運費
    log.debug("get fee");
    var deliveryFeeGetResult = (ResponseEntity<DeliveryFeeGetResponse>)null;
    try {
      deliveryFeeGetResult = deliveryFeeApi.deliveryFeeGet(
          new DeliveryFeeGetRequest()
              .agencyPlanId(agencyPlan.getId())
              .shippingNationCode(orderApplyRequest.getShippingNationCode())
              .shippingPostalCode(orderApplyRequest.getShippingPostalCode())
              .shippingAddress(orderApplyRequest.getShippingAddress())
      );
    } catch(Exception e) {
      log.warn("fail to request logistics-base.deliveryFeeGet. error: [{}]", e.getMessage(), e);
      return ResultUtil.error(
          new OrderApplyResponse(),
          ResponseCode.INTERNAL_REQUEST_ERROR
      );
    }

    if (!deliveryFeeGetResult.getStatusCode().is2xxSuccessful()
        || deliveryFeeGetResult.getBody() == null
        || !deliveryFeeGetResult.getBody().getSuccess()
        || deliveryFeeGetResult.getBody().getData() == null
        || deliveryFeeGetResult.getBody().getData().getDeliveryFee() == null) {
      log.warn("fail to request logistics-base.deliveryFeeGet. response: [{}]", deliveryFeeGetResult);
      return ResultUtil.error(
          new OrderApplyResponse(),
          ResponseCode.INTERNAL_REQUEST_ERROR
      );
    }

    var deliveryFee = deliveryFeeGetResult.getBody().getData().getDeliveryFee();
    var handlingFee = BigDecimal.ZERO;
    //endregion

    //region 計算金額
    // finalOrderAmount = balance * (1 - discount / 100) + deliveryFee + handlingFee
    var finalOrderAmount = cardProduct
        .getPrice().multiply(BigDecimal.valueOf( cardProduct.getQuantity()))
        .multiply(
            BigDecimal.ONE.subtract(
                discount.divide(
                    BigDecimal.valueOf(100)
                )
            )
        )
        .add(deliveryFee)
        .add(handlingFee);

    //endregion

    //region 建立存幣訂單
    log.debug("generate transfer");
    LocalDateTime now = LocalDateTime.now();
    DateTimeFormatter formatter = DateTimeFormatter.ofPattern(orderNumberPattern);
    var randomCode = RandomStringUtils.randomAlphabetic(4).toLowerCase();
    var orderNumber = orderNumberPrefix + now.format(formatter) + randomCode;
    var transferOrderNumber = transferPrefix + now.format(formatter) + randomCode;

    var transfer = new Transfer()
        .orderNumber(transferOrderNumber)
        .userId(orderApplyRequest.getUserId())
        .currency(cardProduct.getCurrency())
        .transferAmount(finalOrderAmount)
        .direction(Direction.DEPOSIT.ordinal())
        .transferStatus(TransferStatus.CREATING.ordinal());

    var transferResult = transferService.transferAdd(transfer);
    if (!transferResult.getSuccess() || transferResult.getData() == null) {
      log.info("fail to insert transfer, response: [{}]", transferResult);
      return ResultUtil.error(
          new OrderApplyResponse(),
          ResponseCode.DB_INSERT_ERROR
      );
    }

    transfer.setId(transferResult.getData().getId());
    //endregion

    //region 建立卡片訂單
    log.debug("generate order");
    var order = new Order();
    BeanUtils.copyProperties(orderApplyRequest, order);
    order
        .orderNumber(orderNumber)
        .transferId(transfer.getId())
        .transferOrderNumber(transferOrderNumber)
        .userFullName(user.getFullName())
        .userFullNameWestern(user.getFullNameWestern())
        .userFullNameReverse(user.getFullNameReverse())
        .userFullNameWesternReverse(user.getFullNameWesternReverse())
        .platformId(userPlatform.getPlatformId())
        .platformName(userPlatform.getPlatformName())
        .agencyPlanId(agencyPlan.getId())
        .platformRegistrationMethod(agencyPlan.getRegistrationMethod())
        .orderAmount(cardProduct.getPrice().multiply(BigDecimal.valueOf(orderApplyRequest.getQuantity())))
        .finalOrderAmount(finalOrderAmount)
        .discount(discount)
        .currency(cardProduct.getCurrency())
        .paymentStatus(PaymentStatus.CREATING.ordinal())
        .shippingStatus(ShippingStatus.NO_NEED_TO_SHIP.ordinal())
        .deliveryFee(deliveryFee)
        .handlingFee(handlingFee);

    log.info("prepare to insert order: [{}]", order);

    var orderAddResult = orderAdd(order);
    if (!orderAddResult.getSuccess() || orderAddResult.getData() == null) {
      log.info("failed to insert card order. response: [{}]", orderAddResult);
      return ResultUtil.error(
          new OrderApplyResponse(),
          ResponseCode.DB_INSERT_ERROR
      );
    }

    log.info("insert card order success. id: [{}]", orderAddResult.getData().getId());

    transfer.setCardOrderId(orderAddResult.getData().getId());

    var transferUpdate = new Transfer()
        .id(transfer.getId())
        .cardOrderId(order.getId());

    log.info("prepare to update transfer [{}] with card order [{}]", transferUpdate, order.getId());

    var transferUpdateResult = transferService.transferUpdate(transferUpdate.getId(), transferUpdate);
    if (!transferUpdateResult.getSuccess() || transferUpdateResult.getData() == null) {
      log.error("fail to update transfer, response: [{}]", transferUpdateResult);
      throw new RollbackException(ResponseCode.DB_UPDATE_ERROR);
    }

    log.info("transfer updated successfully: [{}]", transferUpdate);
    //endregion

    //region 上拋存幣訂單
    log.debug("submit transfer");
    class ThirdPartyTransfer {
      public String OrderNo;
      public String Redirectlink = "http://google.com";
      public ThirdPartyTransfer(String orderNo){
        this.OrderNo = orderNo;
      }
    }
    var submitResult = new ThirdPartyTransfer(transferOrderNumber+"_3rd");

    log.info("deposit result: [{}]", submitResult);

    transfer.setRedirectLink(submitResult.OrderNo);
    transfer.setTransferStatus(TransferStatus.PENDING.ordinal());

    transferUpdateResult = transferService.transferUpdate(transfer.getId(), transfer);
    if (!transferUpdateResult.getSuccess() || transferUpdateResult.getData() == null) {
      log.error("fail to update transfer, response: [{}]", transferUpdateResult);
      throw new RollbackException(ResponseCode.DB_UPDATE_ERROR);
    }
    //endregion

    //region 更新卡片訂單
    var orderUpdate = new OrderUpdateRequest()
        .transferRedirectLink(transfer.getRedirectLink())
        .paymentStatus(PaymentStatus.PENDING.ordinal())
        .paymentDueAt(OffsetDateTime.now().plusHours(5).plusMinutes(50));

    log.info("prepare to update order: [{}]", orderUpdate);

    var orderUpdateResult = orderUpdate(order.getId(), orderUpdate);
    if (!orderUpdateResult.getSuccess() || orderUpdateResult.getData() == null) {
      log.error("failed to update order. response: [{}]", orderUpdateResult);
      throw new RollbackException(ResponseCode.DB_UPDATE_ERROR);
    }

    log.info("update order successfully: [{}]", orderUpdateResult);
    //endregion

    //region 冗余資料更新
    orderGetResult = orderGet(
            new OrderQuery().id(orderAddResult.getData().getId())
    );

    if (!orderGetResult.getSuccess()) {
      log.warn("failed to get card order. response: [{}]", orderGetResult);
      throw new RollbackException(ResponseCode.DB_QUERY_ERROR);
    }

    if (orderGetResult.getData() == null
     || orderGetResult.getData().size() == 0) {
      log.error("no newly added card order [{}]. response: [{}]", order, orderGetResult);
      throw new RollbackException(ResponseCode.SYSTEM_ERROR);
    }

    var userOrder = new UserCardOrder()
            .userId(orderApplyRequest.getUserId())
            .cardOrderId(orderAddResult.getData().getId())
            .orderNumber(orderNumber)
            .cardProductId(orderApplyRequest.getCardProductId())
            .agencyId(agencyPlan.getAgencyId())
            .agencyPlanId(agencyPlan.getId())
            .userAgencyId(userAgency.getId())
            .cardOrderCreatedAt(orderGetResult.getData().get(0).getCreatedAt());

    log.info("prepare to add user card order: [{}]", userOrder);

    var userOrderAddResult = (ResponseEntity<UserCardOrderAddResponse>)null;
    try {
      userOrderAddResult = userOrderApi.userCardOrderAdd(
              userOrder
      );
    } catch(Exception e) {
      log.warn("fail to request user-base.userOrderAdd. error: [{}]", e.getMessage(), e);
      throw new RollbackException(ResponseCode.INTERNAL_REQUEST_ERROR);
    }

    if (!userOrderAddResult.getStatusCode().is2xxSuccessful()
            || userOrderAddResult.getBody() == null) {
      log.warn("fail to request user-base.userOrderAdd. response: [{}]",
              userOrderAddResult);
      throw new RollbackException(ResponseCode.INTERNAL_REQUEST_ERROR);
    }

    if (!userOrderAddResult.getBody().getSuccess()
            || userOrderAddResult.getBody().getData() == null) {
      log.warn("fail to request user-base.userOrderAdd. response: [{}]",
              userOrderAddResult);
      throw new RollbackException(
              ResponseCode.by(userOrderAddResult.getBody().getCode()),
              userOrderAddResult.getBody().getMessage());
    }

    log.info("add user card order successfully: [{}]", userOrderAddResult);

    //endregion

    return ResultUtil.success(
        new OrderApplyResponse()
            .data(
                new OrderApplyResponseAllOfData()
                    .transferRedirectLink(transfer.getRedirectLink())
            )
    );
  }

  @Override
  public OrderCancelResponse orderCancel(Long orderId) {
    return null;
  }

  @Override
  public OrderGetResponse orderGet(OrderQuery orderQuery) {

    var queryResult = list(getQueryWrapper(orderQuery));
    if (queryResult == null) {
      return ResultUtil.success(new OrderGetResponse());
    }
    return ResultUtil.success(
        new OrderGetResponse()
            .data(queryResult)
    );
  }

  @Override
  public OrderGetResponse orderGet(OrderQuery orderQuery, DatabaseLockType databaseLockType) {

    var queryResult = list(getQueryWrapper(orderQuery, databaseLockType));
    if (queryResult == null) {
      return ResultUtil.success(new OrderGetResponse());
    }
    return ResultUtil.success(
        new OrderGetResponse()
            .data(queryResult)
    );
  }

  @Override
  public OrderUpdateResponse orderUpdate(Long orderId, OrderUpdateRequest orderUpdateRequest) {
    var orderQuery = orderUpdateRequest.getQuery();
    if (orderQuery == null) {
      orderQuery = new OrderQuery();
    }
    orderQuery.setId(orderId);

    var orderCopy = new Order();
    BeanUtils.copyProperties(orderUpdateRequest, orderCopy);

    var success = false;
    try {
      success = update(orderCopy, getUpdateWrapper(orderQuery));
    } catch (Exception e) {
      log.warn("fail to update card order, error: [{}]", e.getMessage(), e);
      return ResultUtil.error(
          new OrderUpdateResponse(),
          ResponseCode.DB_UPDATE_ERROR
      );
    }

    if (!success) {
      return ResultUtil.error(
          new OrderUpdateResponse(),
          ResponseCode.DB_UPDATE_FAILED
      );
    }

    return ResultUtil.success(
        new OrderUpdateResponse()
            .data(orderCopy)
    );
  }

  @Override
  public OrderPageResponse orderPage(OrderPageRequest orderPageRequest) {
    Page<Order> page = new Page<>();
    page.setCurrent(orderPageRequest.getPageCurrent());
    page.setSize(orderPageRequest.getPageSize());

    var orderQuery = new OrderQuery();
    BeanUtils.copyProperties(orderPageRequest, orderQuery);

    var queryResult = (IPage<Order>)null;
    try {
      queryResult = page(page, getQueryWrapper(orderQuery, false));
    } catch(Exception e) {
      log.info("fail to page card order, error: [{}]", e.getMessage(), e);
      return ResultUtil.error(
          new OrderPageResponse(),
          ResponseCode.DB_QUERY_ERROR
      );
    }

    return ResultUtil.success(
        new OrderPageResponse()
            .data(new OrderPageResponseAllOfData()
                .total(queryResult.getTotal())
                .pages(queryResult.getPages())
                .size(queryResult.getSize())
                .current(queryResult.getCurrent())
                .records(queryResult.getRecords())));

  }

  @Override
  public OrderLatestExpiredGetResponse orderLatestExpiredGet(
      OrderLatestExpiredGetRequest orderLatestExpiredGetRequest) {
    var queryWrapper = getQueryWrapper(new OrderQuery()
        .userId(orderLatestExpiredGetRequest.getUserId())
        .paymentStatus(PaymentStatus.OVERDUE.ordinal()));
    queryWrapper.orderByDesc(Order::getCreatedAt);
    var queryResult = list(queryWrapper);
    if (queryResult == null || queryResult.size() == 0) {
      return ResultUtil.success(new OrderLatestExpiredGetResponse());
    }

    return ResultUtil.success(
        new OrderLatestExpiredGetResponse()
            .data(queryResult.get(0))
    );
  }

  @Override
  public OrderRepayResponse orderRepay(Long orderId,
      OrderRepayRequest orderRepayRequest) {

    var orderGetResult = orderGet(new OrderQuery()
          .id(orderId)
          .userId(orderRepayRequest.getUserId()),
        DatabaseLockType.UPDATE_LOCK);

    if (!orderGetResult.getSuccess()) {
      log.warn("failed to get card order [{}]. response: [{}]", orderId, orderGetResult);
      return ResultUtil.error(
          new OrderRepayResponse(),
          ResponseCode.DB_QUERY_ERROR
      );
    }

    if (orderGetResult.getData() == null
    || orderGetResult.getData().size() == 0) {
      log.info("order [{}] not belong to this user [{}]", orderId, orderRepayRequest.getUserId());
      return ResultUtil.error(
          new OrderRepayResponse(),
          ResponseCode.USER_CARD_ORDER_NOT_FOUND
      );
    }

    if (!orderGetResult.getData().get(0).getPaymentStatus().equals(PaymentStatus.OVERDUE.ordinal())
    || !orderGetResult.getData().get(0).getPaymentStatus().equals(PaymentStatus.SUBMISSION_FAILED.ordinal())) {
      log.info("unable to repay order [{}] because it's not overdue or failed at submission", orderId);
      return ResultUtil.error(
          new OrderRepayResponse(),
          ResponseCode.CARD_ORDER_NOT_OVERDUE
      );
    }

    var oldTransferResult = transferService.transferGet(
        new Transfer()
            .id(orderGetResult.getData().get(0).getTransferId()),
        DatabaseLockType.UPDATE_LOCK
    );

    if (!oldTransferResult.getSuccess()) {
      log.info("failed to get transfer [{}]. response: [{}]", orderGetResult.getData().get(0).getTransferId(), oldTransferResult);
      return ResultUtil.error(
          new OrderRepayResponse(),
          ResponseCode.DB_QUERY_ERROR
      );
    }

    if (oldTransferResult.getData() == null
      || oldTransferResult.getData().size() == 0) {
      log.info("transfer [{}] not exist", orderGetResult.getData().get(0).getTransferId());
      return ResultUtil.error(
          new OrderRepayResponse(),
          ResponseCode.MALFORMED_EXISTED_DATA_ERROR
      );
    }

    var oldTransfer = oldTransferResult.getData().get(0);

    var transferUpdate = new Transfer()
        .id(oldTransfer.getId())
        .transferStatus(TransferStatus.REPAY.ordinal());

    var transferUpdateResult = transferService.transferUpdate(
        oldTransfer.getId(),
        transferUpdate);
    if (!transferUpdateResult.getSuccess()
        || transferUpdateResult.getData() == null
        || transferUpdateResult.getData().getId() == null) {
      return ResultUtil.error(
          new OrderRepayResponse(),
          ResponseCode.DB_UPDATE_ERROR
      );
    }

    // 新增訂單編號
    var newTransferOrderNumber = oldTransfer.getOrderNumber();
    var randomCode = RandomStringUtils.randomAlphabetic(4).toLowerCase();
    newTransferOrderNumber =
        newTransferOrderNumber.substring(0, orderNumberPattern.length() + transferPrefix.length())
            + randomCode;

    var newTransfer = new Transfer()
        .cardOrderId(orderId)
        .orderNumber(newTransferOrderNumber)
        .userId(oldTransfer.getUserId())
        .currency(oldTransfer.getCurrency())
        .transferAmount(oldTransfer.getTransferAmount())
        .direction(oldTransfer.getDirection())
        .transferStatus(TransferStatus.CREATING.ordinal());

    var transferAddResult = transferService.transferAdd(newTransfer);
    if (!transferAddResult.getSuccess() || transferAddResult.getData() == null) {
      log.info("fail to insert new transfer [{}], response: [{}]", newTransfer, transferAddResult);
      throw new RollbackException(ResponseCode.DB_INSERT_ERROR);
    }

    newTransfer.setId(transferAddResult.getData().getId());

    class ThirdPartyTransfer {
      public String OrderNo;
      public String Redirectlink = "http://google.com";
      public ThirdPartyTransfer(String orderNo){
        this.OrderNo = orderNo;
      }
    }
    var submitResult = new ThirdPartyTransfer(newTransferOrderNumber+"3rd");

    newTransfer.setRedirectLink(submitResult.OrderNo);
    newTransfer.setTransferStatus(TransferStatus.PENDING.ordinal());

    var newTransferUpdateResult = transferService.transferUpdate(newTransfer.getId(), newTransfer);
    if (!newTransferUpdateResult.getSuccess() || newTransferUpdateResult.getData() == null) {
      log.info("fail to update new transfer, response: [{}]", newTransferUpdateResult);
      throw new RollbackException(ResponseCode.DB_UPDATE_ERROR);
    }

    var orderUpdate = new OrderUpdateRequest()
        .transferId(newTransfer.getId())
        .paymentStatus(PaymentStatus.PENDING.ordinal())
        .paymentDueAt(OffsetDateTime.now().plusHours(5).plusMinutes(50));
    var orderUpdateResult = orderUpdate(orderId, orderUpdate);
    if (!orderUpdateResult.getSuccess() || orderUpdateResult.getData() == null) {
      log.info("fail to update card order [{}], response: [{}]", orderUpdate,
          orderUpdateResult);
      throw new RollbackException(ResponseCode.DB_UPDATE_ERROR);
    }

    return ResultUtil.success(
        new OrderRepayResponse()
            .data(
                new OrderApplyResponseAllOfData()
                    .transferRedirectLink(newTransfer.getRedirectLink())
            )
    );
  }
}
