package com.linkpay.orderBase.task;

import com.linkpay.commonModule.constant.DatabaseLockType;
import com.linkpay.commonModule.constant.order.PaymentStatus;
import com.linkpay.orderBase.model.OrderQuery;
import com.linkpay.orderBase.model.OrderUpdateRequest;
import com.linkpay.orderBase.service.OrderService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import io.seata.spring.annotation.GlobalTransactional;
import java.time.Duration;
import java.time.OffsetDateTime;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.logging.*;

@Component
@Slf4j
public class CheckCardOrderOverdueXxlJob extends XxlJobBase{

  @Autowired
  private OrderService cardOrderService;

  @XxlJob("checkCardOrderOverdue")
  @GlobalTransactional
  @Transactional
  public void checkCardOrderOverdueXxlJobHandler() {

    var nowTime = OffsetDateTime.now();

    log(Level.FINE, "checkCardOrderOverdue start at [{}]", nowTime);

    var cardOrderGet = cardOrderService.orderGet(
        new OrderQuery()
            .paymentStatus(PaymentStatus.PENDING.ordinal())
            .paymentDueAtTo(nowTime)
    );

    if (!cardOrderGet.getSuccess()) {
      log(Level.WARNING, "fail to get card order, response: [{}]", cardOrderGet);
//      throw new RollbackException(ResponseCode.DB_QUERY_ERROR);
      XxlJobHelper.handleSuccess();
    }

    var failCount = 0;
    if (cardOrderGet.getData() != null) {
      for (var o : cardOrderGet.getData()) {
        var cardOrderGetForUpdateResult = cardOrderService.orderGet(
            new OrderQuery()
                .id(o.getId())
                .paymentStatus(PaymentStatus.PENDING.ordinal())
                .paymentDueAtTo(nowTime),
            DatabaseLockType.UPDATE_LOCK
        );

        if (!cardOrderGetForUpdateResult.getSuccess()
        || cardOrderGetForUpdateResult.getData() == null
        || cardOrderGetForUpdateResult.getData().size() == 0) {
          continue;
        }

        var cardOrderUpdateResult = cardOrderService.orderUpdate(
            o.getId(),
            new OrderUpdateRequest()
                .paymentStatus(PaymentStatus.OVERDUE.ordinal())
        );

        if (!cardOrderUpdateResult.getSuccess()) {
          log(Level.WARNING, "fail to update card order [{}], response: [{}]", o, cardOrderGet);
          continue;
        }

        log(Level.FINE, "update card order [{}] status to overdue", o.getId());
      }

      if (cardOrderGet.getData().size() > 0) {
        log(Level.INFO, "update card orders [{}/{}]", cardOrderGet.getData().size() - failCount, cardOrderGet.getData().size());
      }
    }

    var duration = Duration.between(
        nowTime.toLocalTime(),
        OffsetDateTime.now().toLocalTime()
    );

    log(Level.INFO, "time cost: [{}]s", ((double)duration.getNano())/1000000000d);

    if (cardOrderGet.getData().size() > 0) {
      XxlJobHelper.handleSuccess(String.format("update card orders [%d/%d]", cardOrderGet.getData().size() - failCount, cardOrderGet.getData().size()));
      return;
    }

    XxlJobHelper.handleSuccess();
  }

}
