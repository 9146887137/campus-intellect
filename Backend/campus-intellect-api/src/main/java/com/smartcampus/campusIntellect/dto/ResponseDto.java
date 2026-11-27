package com.smartcampus.campusIntellect.dto;

public class ResponseDto<T> {
    private T response;
    private int status;
    private String msg;

    public ResponseDto(T response, int status, String msg) {
        this.response = response;
        this.status = status;
        this.msg = msg;
    }

    public T getResponse() {
        return response;
    }

    public void setResponse(T response) {
        this.response = response;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public String getMsg() {
        return msg;
    }

    public void setMsg(String msg) {
        this.msg = msg;
    }
}
