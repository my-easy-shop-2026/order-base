package com.linkpay.orderBase.util.chippayUtil;

import com.baomidou.mybatisplus.core.toolkit.ObjectUtils;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.linkpay.commonModule.constant.ResponseCode;
import com.linkpay.commonModule.constant.order.PaymentStatus;
import com.linkpay.commonModule.http.HttpUtil;
import com.linkpay.commonModule.result.Result;
import com.linkpay.orderBase.util.SignUtil;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class ChippayUtil {

  @Autowired
  HttpUtil httpUtil;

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

  public Result<RechargeOrderDTO> submit(Long transferId, String transferOrderNumber, BigDecimal orderAmount) {
    //region 上拋存幣訂單
    Map<String, String> entity = new HashMap();
    entity.put("asyncUrl", depositCallbackUrl + "/" + transferId + "/confirm");
    entity.put("syncUrl", "");
    entity.put("companyId", depositCompanyId);
    entity.put("companyOrderNo", transferOrderNumber);
    entity.put("goodsName", depositGoodsName);
    entity.put("rechargeAmount", orderAmount.toString());
    entity.put("rechargeCoin", depositCoin);

    String baseString = SignUtil.createBaseString(entity);

    try {
      String sign = SignUtil.signRSA(baseString, depositKey, depositAlgorithmKey,
          depositAlgorithmSignature);
      entity.put("sign", sign);
    } catch (Exception e) {
      log.error("fail to sign. error: [{}]", e.getMessage(), e);
      return new Result()
          .success(false)
          .code(ChippayResponseCode.SIGNATURE_FAILED.ordinal());
    }

    Gson gson = new Gson();
    Type gsonType = new TypeToken<HashMap>() {
    }.getType();
    var entityString = gson.toJson(entity, gsonType);

    var clientResponse = httpUtil.post(depositUrl, null, entityString, null);
    log.info("deposit body: [{}], response: [{}]", entityString, clientResponse);
    if (!clientResponse.getSuccess() || ObjectUtils.isEmpty(clientResponse.getData().getData())) {
      log.info("fail to call deposit url, response: [{}]", clientResponse);

      return new Result()
          .success(false)
          .code(ChippayResponseCode.HTTP_REQUEST_FAILED.ordinal());
    }

    var classType = new TypeToken<ChippayResult<RechargeOrderDTO>>() {}.getType();
    var depositResult = (ChippayResult<RechargeOrderDTO>) gson.fromJson(
        clientResponse.getData().getData(), classType);
    if (!depositResult.getSuccess() || depositResult.getData() == null) {
      log.info("deposit not success, response: [{}]", depositResult);

      return new Result()
          .success(false)
          .code(ChippayResponseCode.RESPONSE_PARSING_ERROR.ordinal());
    }

    return new Result()
        .success(true)
        .code(ChippayResponseCode.SUCCESS.ordinal())
        .data(depositResult.getData());
  }

}
