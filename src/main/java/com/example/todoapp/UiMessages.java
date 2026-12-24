package com.example.todoapp;

import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

@Component
public class UiMessages {

    private final MessageSource messages;

    public UiMessages(MessageSource messages) {
        this.messages = messages;
    }

    public String get(String key, Object... arguments) {
        return messages.getMessage(key, arguments, LocaleContextHolder.getLocale());
    }

    public String category(String value) {
        return value == null ? "" : messages.getMessage("category." + value, null, value, LocaleContextHolder.getLocale());
    }
}
