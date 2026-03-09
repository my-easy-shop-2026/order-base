package com.linkpay.orderBase.util.chippayUtil;

import lombok.*;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ChippayResult<T> {

  private Integer code;
  private String msg;
  private Boolean success;
  private T data;

  public ChippayResult<T> code(Integer code) {
    this.code = code;
    return this;
  }

  public ChippayResult<T> success(Boolean success) {
    this.success = success;
    return this;
  }

  public ChippayResult<T> msg(String msg) {
    this.msg = msg;
    return this;
  }

  public ChippayResult<T> data(T data) {
    this.data = data;
    return this;
  }

}

