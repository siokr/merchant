package com.sim.merchant.exception;

import com.sim.merchant.controller.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常出口。
 *
 * <p>整改前项目没有任何 {@code @RestControllerAdvice}：参数非法时返回 Spring 默认错误页，
 * 校验失败与程序缺陷无法区分。这里只接管「请求本身不合法」的三类异常，
 * 业务异常仍由各 Controller 的 try/catch 转换为 {@code Result.fail}，
 * 以便逐步迁移（见 ROADMAP.md T2.6）。</p>
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** Bean Validation 失败（@Valid + @Min/@Max/@NotNull） */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result handleValidation(MethodArgumentNotValidException e) {
        String msg = e.getBindingResult().getFieldErrors().stream()
            .findFirst()
            .map(err -> err.getDefaultMessage())
            .orElse("请求参数不合法");
        return Result.fail(msg);
    }

    /** 请求体无法解析（JSON 语法错误、字段类型不匹配等） */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result handleUnreadable(HttpMessageNotReadableException e) {
        log.debug("请求体解析失败: {}", e.getMessage());
        return Result.fail("请求体格式错误");
    }

    /** 缺少必填的查询参数 */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result handleMissingParam(MissingServletRequestParameterException e) {
        return Result.fail("缺少必要参数: " + e.getParameterName());
    }
}
