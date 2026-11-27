package com.smartcampus.campusIntellect.exception.generic;

public class BusinessException extends RuntimeException {

    public BusinessException(String msg) {
        super(msg);
    }

    @Override
    public String getMessage() {
        return super.getMessage();
    }
}
