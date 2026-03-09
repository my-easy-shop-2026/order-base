package com.linkpay.orderBase.util.chippayUtil;

import com.linkpay.commonModule.constant.ResponseCode;
import java.util.stream.Stream;

public enum ChippayResponseCode {

  // general
  NONE(0, "none"),
  SUCCESS(200, "success"),//成功
  SIGNATURE_FAILED(-1, "signature failed"),
  HTTP_REQUEST_FAILED(-2, "http request failed"),
  RESPONSE_PARSING_ERROR(-3, "response parsing error"),
  ;

  private Integer code;

  private String message;

  ChippayResponseCode(Integer code, String message) {
    this.code = code;
    this.message = message;
  }

  public static ResponseCode by(Integer code) {
    return Stream.of(ResponseCode.values())
        .filter(v -> v.getCode().equals(code))
        .findFirst()
        .orElseThrow(() -> new IllegalArgumentException("code not exist"));
  }

  public Integer getCode() {
    return this.code;
  }

  public String getMessage() {
    return this.message;
  }
}
