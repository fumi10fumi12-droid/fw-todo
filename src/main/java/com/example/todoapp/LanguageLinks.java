package com.example.todoapp;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.util.UriComponentsBuilder;

@ControllerAdvice(annotations = org.springframework.stereotype.Controller.class)
public class LanguageLinks {

    private static final Pattern PAGES = Pattern.compile(
            "/(?:todos(?:/new|/[0-9]+(?:/(?:edit|delete))?)?|login|register|calendar|admin/users(?:/[0-9]+/edit)?)?");
    private static final List<String> PARAMETERS = List.of("keyword", "category", "order", "sort", "direction",
            "showCompleted", "trash", "page", "year", "month", "date", "view", "error", "logout", "registered");

    @ModelAttribute("languageLinks")
    public Map<String, String> languageLinks(HttpServletRequest request) {
        if (!"GET".equals(request.getMethod())) {
            return null;
        }
        String context = request.getContextPath();
        String path = request.getRequestURI().substring(context.length());
        boolean samePage = PAGES.matcher(path).matches();
        Map<String, String> links = new LinkedHashMap<>();
        for (String language : List.of("ja", "en")) {
            UriComponentsBuilder uri = UriComponentsBuilder.fromPath(context + (samePage ? path : "/todos"));
            Map<String, String> variables = new LinkedHashMap<>();
            if (samePage) {
                for (String parameter : PARAMETERS) {
                    String value = request.getParameter(parameter);
                    if (value != null) {
                        uri.queryParam(parameter, "{" + parameter + "}");
                        variables.put(parameter, value);
                    }
                }
            }
            links.put(language, uri.queryParam("lang", language).encode().buildAndExpand(variables).toUriString());
        }
        return links;
    }
}
