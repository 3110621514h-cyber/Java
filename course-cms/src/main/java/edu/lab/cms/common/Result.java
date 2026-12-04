package edu.lab.cms.common;

import java.io.Serializable;

/**
 * 统一返回结构：code/message/data。
 * CMS 成功业务码为 0，错误码与 HTTP 状态对应。
 */
public class Result<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final int CODE_OK = 0;

    private Integer code;
    private String message;
    private T data;

    public Result() {
    }

    public Result(Integer code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
    }

    public static <T> Result<T> ok(T data) {
        return new Result<>(CODE_OK, "OK", data);
    }

    public Integer getCode() {
        return code;
    }

    public void setCode(Integer code) {
        this.code = code;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }
}
