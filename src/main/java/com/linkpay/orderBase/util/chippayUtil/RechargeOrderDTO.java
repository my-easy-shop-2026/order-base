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
public class RechargeOrderDTO implements Serializable {

  private static final long serialVersionUID = 1L;

  private String companyOrderNo;

  private String link;

  private OrderAddressesDTO orderAddressesDTO;
}
