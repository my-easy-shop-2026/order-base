package com.linkpay.orderBase.common.exception;

import com.linkpay.commonModule.constant.ResponseCode;
import com.linkpay.commonModule.result.Result;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@ControllerAdvice
@RestController
public class GlobalException {

    private static final Logger log = LoggerFactory.getLogger(GlobalException.class);

    @ExceptionHandler
    public Result handle(Exception e) {
        if (e instanceof RollbackException) {
            RollbackException rollbackException = (RollbackException) e;
            return new Result()
                    .responseCode(rollbackException.getResponseCode())
                    .message(rollbackException.getMessage());
        }
        log.error("系统异常：{}", e.toString(), e);
        return new Result().responseCode(ResponseCode.SYSTEM_ERROR);
    }


}
