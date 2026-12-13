package com.sim.merchant.controller;

import lombok.Data;

@Data
public class Result {
    private boolean success;
    private String msg;
    private Object data;

    public static Result success(Object data) {
        Result r = new Result();
        r.setSuccess(true);
        r.setMsg("操作成功");
        r.setData(data);
        return r;
    }
    
    public static Result success() {
        Result r = new Result();
        r.setSuccess(true);
        r.setMsg("操作成功");
        return r;
    }

    public static Result fail(String msg) {
        Result r = new Result();
        r.setSuccess(false);
        r.setMsg(msg);
        return r;
    }
}
