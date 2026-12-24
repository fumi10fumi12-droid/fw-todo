package com.example.todoapp.error;

import java.io.IOException;
import java.io.UncheckedIOException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@ControllerAdvice
@Order(Ordered.LOWEST_PRECEDENCE)
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    static final String ERROR_CAUSE = GlobalExceptionHandler.class.getName() + ".cause";

    @ExceptionHandler(BusinessException.class)
    public void handleBusinessException(BusinessException exception, HttpServletRequest request,
            HttpServletResponse response) throws IOException {
        sendError(exception, exception.getStatus(), request, response);
    }

    @ExceptionHandler(Exception.class)
    public void handleUnexpectedException(Exception exception, HttpServletRequest request,
            HttpServletResponse response) throws Exception {
        if (exception instanceof AccessDeniedException || exception instanceof AuthenticationException) {
            throw exception;
        }
        sendError(exception, HttpStatus.INTERNAL_SERVER_ERROR, request, response);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception exception, Object body, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        ServletWebRequest servletRequest = (ServletWebRequest) request;
        HttpServletResponse response = servletRequest.getResponse();
        if (response != null && !response.isCommitted()) {
            headers.forEach((name, values) -> values.forEach(value -> response.addHeader(name, value)));
            try {
                sendError(exception, status, servletRequest.getRequest(), response);
            } catch (IOException failure) {
                throw new UncheckedIOException(failure);
            }
        }
        return null;
    }

    private static void sendError(Exception exception, HttpStatusCode status, HttpServletRequest request,
            HttpServletResponse response) throws IOException {
        if (!response.isCommitted()) {
            request.setAttribute(ERROR_CAUSE, exception);
            response.sendError(status.value());
        }
    }
}
