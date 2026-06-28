package com.selfproject.gateway.model;

/**
 * 统一返回体 Result<T>（苍穹外卖标准格式）
 * <p>
 * 所有 Controller 返回值都用这个包装：
 * - 成功: Result.success(data)
 * - 失败: Result.error(code, msg)
 */
public class Result<T> {

    private Integer code;
    private String msg;
    private T data;

    public Result() {}

    public Result(Integer code, String msg, T data) {
        this.code = code;
        this.msg = msg;
        this.data = data;
    }

    public static <T> Result<T> success(T data) {
        return new Result<>(200, "success", data);
    }

    public static <T> Result<T> error(Integer code, String msg) {
        return new Result<>(code, msg, null);
    }

    public Integer getCode() { return code; }
    public void setCode(Integer code) { this.code = code; }
    public String getMsg() { return msg; }
    public void setMsg(String msg) { this.msg = msg; }
    public T getData() { return data; }
    public void setData(T data) { this.data = data; }
}
