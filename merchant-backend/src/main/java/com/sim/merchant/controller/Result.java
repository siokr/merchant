package com.sim.merchant.controller;

import lombok.Data;

/**
 * 统一响应体。
 *
 * <p>{@code code} 为 0 表示成功；非 0 表示失败（用于前端区分「未登录」「参数非法」「业务规则」）。
 * 引入它是为了让 401/403 之类的错误也能走同一个 JSON 契约，
 * 而不是 Spring 默认的错误页（见 ROADMAP T2.6）。</p>
 */
@Data
public class Result {

    /** 成功 */
    public static final int CODE_OK = 0;
    /** 未登录或令牌失效 */
    public static final int CODE_UNAUTHORIZED = 40100;
    /** 无权访问该资源 */
    public static final int CODE_FORBIDDEN = 40300;
    /** 通用业务失败 */
    public static final int CODE_BUSINESS_ERROR = 40000;

    private boolean success;
    private int code;
    private String msg;
    private Object data;

    public static Result success(Object data) {
        Result r = new Result();
        r.setSuccess(true);
        r.setCode(CODE_OK);
        r.setMsg("操作成功");
        r.setData(data);
        return r;
    }

    public static Result success() {
        Result r = new Result();
        r.setSuccess(true);
        r.setCode(CODE_OK);
        r.setMsg("操作成功");
        return r;
    }

    public static Result fail(String msg) {
        return fail(CODE_BUSINESS_ERROR, msg);
    }

    public static Result fail(int code, String msg) {
        Result r = new Result();
        r.setSuccess(false);
        r.setCode(code);
        r.setMsg(msg);
        return r;
    }
}
