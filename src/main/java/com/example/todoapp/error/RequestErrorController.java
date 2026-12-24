package com.example.todoapp.error;

import java.io.IOException;
import java.util.Map;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.ModelAndView;
import tools.jackson.databind.ObjectMapper;

@Controller
public class RequestErrorController implements ErrorController {

    private final ErrorPresentation errors;
    private final ObjectMapper json;

    public RequestErrorController(ErrorPresentation errors, ObjectMapper json) {
        this.errors = errors;
        this.json = json;
    }

    @RequestMapping("/error")
    public ModelAndView error(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Integer code = (Integer) request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        int status = request.getDispatcherType() == DispatcherType.ERROR && code != null ? code : 404;
        String path = (String) request.getAttribute(RequestDispatcher.ERROR_REQUEST_URI);
        if (path == null) {
            path = request.getRequestURI();
        }
        Throwable cause = (Throwable) request.getAttribute(GlobalExceptionHandler.ERROR_CAUSE);
        if (cause == null) {
            cause = (Throwable) request.getAttribute(RequestDispatcher.ERROR_EXCEPTION);
        }
        Map<String, Object> body = errors.describe(status, path, request.getMethod(), cause);
        response.setStatus(status);
        String localPath = path.startsWith(request.getContextPath()) ? path.substring(request.getContextPath().length()) : path;
        if ("/api".equals(localPath) || localPath.startsWith("/api/")) {
            response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
            json.writeValue(response.getOutputStream(), body);
            return null;
        }
        String view = status == HttpStatus.NOT_FOUND.value() ? "error/404" : status >= 500 ? "error/500" : "error";
        return new ModelAndView(view, body);
    }
}
