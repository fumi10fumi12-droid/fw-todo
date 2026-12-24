package com.example.todoapp.api;

import java.time.LocalDate;

import com.example.todoapp.SmartDateParser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DateParseController {
    private final SmartDateParser parser;
    public DateParseController(SmartDateParser parser) { this.parser = parser; }

    @GetMapping("/api/date/parse")
    public ParseResult parse(@RequestParam String input) {
        try {
            LocalDate date = parser.parse(input);
            return new ParseResult(input, date, true);
        } catch (RuntimeException exception) {
            return new ParseResult(input, null, false);
        }
    }

    public record ParseResult(String input, LocalDate date, boolean valid) { }
}
