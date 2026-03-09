package com.linkpay.orderBase.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.linkpay.commonModule.constant.DatabaseLockType;
import com.linkpay.orderBase.model.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

public interface OrderService extends IService<Order> {

    OrderAddResponse orderAdd(Order order);

    OrderApplyResponse orderBuy(OrderApplyRequest orderApplyRequest);

    OrderCancelResponse orderCancel(Long orderId);

    OrderGetResponse orderGet(OrderQuery orderQuery);

    OrderGetResponse orderGet(OrderQuery orderQuery, DatabaseLockType databaseLockType);

    OrderUpdateResponse orderUpdate(Long orderId, OrderUpdateRequest orderUpdateRequest);

    OrderPageResponse orderPage(OrderPageRequest orderPageRequest);

    OrderLatestExpiredGetResponse orderLatestExpiredGet(OrderLatestExpiredGetRequest orderLatestExpiredGetRequest);

    OrderRepayResponse orderRepay(Long orderId,
                                          OrderRepayRequest orderRepayRequest);
}
