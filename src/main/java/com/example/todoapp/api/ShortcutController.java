package com.example.todoapp.api;

import java.util.List;

import com.example.todoapp.UiMessages;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ShortcutController {

    private final UiMessages messages;

    public ShortcutController(UiMessages messages) {
        this.messages = messages;
    }

    @GetMapping("/api/shortcuts")
    public List<Shortcut> shortcuts() {
        return List.of(
                new Shortcut("Ctrl+N", messages.get("shortcut.new")),
                new Shortcut("Ctrl+S", messages.get("shortcut.save")),
                new Shortcut("Ctrl+F", messages.get("shortcut.search")),
                new Shortcut("↑ / ↓", messages.get("shortcut.move")),
                new Shortcut("Enter", messages.get("shortcut.open")),
                new Shortcut("Space", messages.get("shortcut.select")),
                new Shortcut("?", messages.get("shortcut.help")),
                new Shortcut("Escape", messages.get("shortcut.escape")));
    }

    public record Shortcut(String keys, String action) {
    }
}
