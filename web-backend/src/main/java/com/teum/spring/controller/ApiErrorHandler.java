package com.teum.spring.controller;

import com.teum.service.ServiceError;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiErrorHandler {
    @ExceptionHandler(ServiceError.class)
    public ResponseEntity<String> onServiceError(ServiceError e) {
        return ApiSupport.json(e.status,Map.of("error",e.code,"message",e.getMessage()));
    }
    @ExceptionHandler(org.springframework.web.HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<String> onUnsupportedMethod(org.springframework.web.HttpRequestMethodNotSupportedException e) {
        return ApiSupport.json(405,Map.of("error","METHOD_NOT_ALLOWED"));
    }
    @ExceptionHandler(org.springframework.web.server.ResponseStatusException.class)
    public ResponseEntity<String> onResponseStatus(org.springframework.web.server.ResponseStatusException e) {
        return ApiSupport.json(e.getStatusCode().value(),Map.of("error","NOT_FOUND"));
    }
    @ExceptionHandler(org.springframework.web.servlet.resource.NoResourceFoundException.class)
    public ResponseEntity<String> onMissingResource(org.springframework.web.servlet.resource.NoResourceFoundException e) {
        return ApiSupport.json(404,Map.of("error","NOT_FOUND"));
    }
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> onInvalidArgument(IllegalArgumentException e) {
        return ApiSupport.json(400,Map.of("error","BAD_REQUEST","message","요청 데이터를 확인해 주세요."));
    }
    @ExceptionHandler(Exception.class)
    public ResponseEntity<String> onUnexpected(Exception e) {
        java.util.logging.Logger.getLogger(getClass().getName()).log(java.util.logging.Level.SEVERE,"API failure",e);
        return ApiSupport.json(500,Map.of("error","INTERNAL_ERROR","message","서버 오류가 발생했습니다."));
    }
}
