package com.linkpay.orderBase.task;

import com.xxl.job.core.context.XxlJobHelper;
import java.util.logging.Level;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class XxlJobBase {

  public static boolean log(Level level, String appendLogPattern, Object... appendLogArguments) {
    if (Level.SEVERE.equals(level)) {
      log.error(appendLogPattern, appendLogArguments);
    } else if (Level.WARNING.equals(level)) {
      log.warn(appendLogPattern, appendLogArguments);
    } else if (Level.FINE.equals(level)) {
      log.debug(appendLogPattern, appendLogArguments);
    } else {
      log.info(appendLogPattern, appendLogArguments);
    }
    return XxlJobHelper.log(appendLogPattern, appendLogArguments);
  }

}
