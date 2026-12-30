package com.library.LibraryManagement.exception;

import com.library.LibraryManagement.payload.ResponseData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ResponseData> handleBusinessException(BusinessException e) {
        return error(e.getStatus(), e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ResponseData> handleInvalidInput(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(this::describe)
                .sorted()
                .collect(Collectors.joining("; "));
        return error(HttpStatus.BAD_REQUEST, message);
    }

    /** Safety net for what the services do not check first, such as two requests adding the same value at once. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ResponseData> handleDataIntegrityViolation(DataIntegrityViolationException e) {
        logger.warn("Database constraint violated: {}", e.getMostSpecificCause().getMessage());
        return error(HttpStatus.CONFLICT, "Dữ liệu không hợp lệ, bị trùng hoặc đang được sử dụng");
    }

    @ExceptionHandler(FileStorageException.class)
    public ResponseEntity<ResponseData> handleFileStorage(FileStorageException e) {
        logger.error(e.getMessage(), e);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, e.getMessage());
    }

    private String describe(FieldError fieldError) {
        // The default message of a type mismatch exposes Java class names
        String reason = fieldError.isBindingFailure() ? "giá trị không hợp lệ" : fieldError.getDefaultMessage();
        return fieldError.getField() + ": " + reason;
    }

    private ResponseEntity<ResponseData> error(HttpStatus status, String message) {
        ResponseData responseData = new ResponseData();
        responseData.setStatus(status.value());
        responseData.setSuccess(false);
        responseData.setDesc(message);
        return new ResponseEntity<>(responseData, status);
    }
}
