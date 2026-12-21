package com.wooridongne.pilates.common;

import org.springframework.http.HttpStatus;

// 요청을 처리할 수 없는 이유와 앱에서 구분할 오류 코드를 함께 전달한다.
public class ApiException extends RuntimeException {
    private final HttpStatus status;
    private final String code;

    public ApiException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }
}
