package com.example.todoapp.error;

import java.util.Map;

import com.example.todoapp.api.TodoApiController;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(basePackageClasses = TodoApiController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RestApiExceptionHandler {

    private final ErrorPresentation errors;

    public RestApiExceptionHandler(ErrorPresentation errors) {
        this.errors = errors;
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Map<String, Object>> handleBusinessException(BusinessException exception,
            HttpServletRequest request) {
        return ResponseEntity.status(exception.getStatus())
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(errors.describe(exception.getStatus().value(), request.getRequestURI(),
                        request.getMethod(), exception));
    }
}
