package com.library.LibraryManagement.exception;

import com.library.LibraryManagement.payload.ResponseData;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ResponseData> handleBusinessException(BusinessException e) {
        ResponseData responseData = new ResponseData();
        responseData.setStatus(e.getStatus().value());
        responseData.setSuccess(false);
        responseData.setDesc(e.getMessage());
        return new ResponseEntity<>(responseData, e.getStatus());
    }
}
