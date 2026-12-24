package com.example.todoapp.error;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import com.example.todoapp.UiMessages;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
class ErrorPresentation {

    private static final Logger log = LoggerFactory.getLogger(ErrorPresentation.class);
    private final boolean showTrace;
    private final UiMessages messages;

    ErrorPresentation(Environment environment, UiMessages messages) {
        this.messages = messages;
        this.showTrace = environment.matchesProfiles("dev & !prod & !production");
    }

    Map<String, Object> describe(int status, String path, String method, Throwable exception) {
        HttpStatus knownStatus = HttpStatus.resolve(status);
        String title = knownStatus == null ? "Request Failed" : knownStatus.getReasonPhrase();
        String detail = exception instanceof BusinessException business ? messages.get(business.getMessage()) : switch (status) {
            case 400 -> messages.get("error.badRequest");
            case 403 -> messages.get("error.forbidden");
            case 404 -> messages.get("error.notFound");
            default -> status >= 500 ? messages.get("error.server") : messages.get("error.request");
        };
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("type", "about:blank");
        body.put("title", title);
        body.put("status", status);
        body.put("detail", detail);
        body.put("instance", path);

        // Exception messages may include submitted values, so collect only class names and frames.
        if (status >= 500) {
            String trace = exception == null ? "" : stackFrames(exception);
            log.error("リクエストの処理に失敗しました。method={} status={}\n{}", method, status, trace);
            if (showTrace && !trace.isEmpty()) {
                body.put("trace", trace);
            }
        } else if (exception instanceof BusinessException) {
            log.warn("業務処理を完了できませんでした。method={} status={} type={}",
                    method, status, exception.getClass().getSimpleName());
        }
        return body;
    }

    private static String stackFrames(Throwable exception) {
        Set<Throwable> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        StringBuilder frames = new StringBuilder();
        for (Throwable cause = exception; cause != null && seen.add(cause); cause = cause.getCause()) {
            if (!frames.isEmpty()) {
                frames.append("Caused by: ");
            }
            frames.append(cause.getClass().getName()).append('\n');
            for (StackTraceElement frame : cause.getStackTrace()) {
                frames.append("\tat ").append(frame).append('\n');
            }
        }
        return frames.toString();
    }
}
