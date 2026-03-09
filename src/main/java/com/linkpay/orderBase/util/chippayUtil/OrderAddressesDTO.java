package com.linkpay.orderBase.util.chippayUtil;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class OrderAddressesDTO implements Serializable {
  private static final long serialVersionUID = 1L;

  private String btcAddress;

  private String ethAddress;

  private String erc20Address;

  private String trc20Address;
}