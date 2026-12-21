package com.wooridongne.pilates.common;

import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

// 앱에서 모든 오류를 같은 형식으로 읽을 수 있도록 응답을 만든다.
@RestControllerAdvice
class ApiExceptionHandler {
    record ErrorResponse(String code, String message) {}

    @ExceptionHandler(ApiException.class)
    ResponseEntity<ErrorResponse> handle(ApiException exception) {
        return ResponseEntity.status(exception.getStatus())
                .body(new ErrorResponse(exception.getCode(), exception.getMessage()));
    }

    // 날짜, 수업 번호, 예약 번호의 형식이나 값이 잘못된 경우다.
    @ExceptionHandler({MissingServletRequestParameterException.class, MethodArgumentTypeMismatchException.class,
            MethodArgumentNotValidException.class, HttpMessageNotReadableException.class,
            HandlerMethodValidationException.class})
    ResponseEntity<ErrorResponse> invalidRequest() {
        return ResponseEntity.badRequest()
                .body(new ErrorResponse("INVALID_REQUEST", "요청한 날짜 또는 번호를 확인해 주세요."));
    }
}
