package com.example.todoapp;

import java.util.Map;
import java.util.List;

import com.example.todoapp.security.TodoUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {
    private final DashboardService dashboard;
    private final UiMessages messages;
    public DashboardController(DashboardService dashboard, UiMessages messages) { this.dashboard = dashboard; this.messages = messages; }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal TodoUser user, Model model) {
        Map<String, Object> stats = dashboard.stats(user.getId());
        model.addAllAttributes(stats);
        model.addAttribute("statusLabels", List.of(messages.get("todo.incomplete"), messages.get("todo.completed")));
        model.addAttribute("dailyLabel", messages.get("dashboard.completed"));
        model.addAttribute("categoryLabel", messages.get("dashboard.total"));
        model.addAttribute("heatmapLabel", messages.get("heatmap.activity"));
        model.addAttribute("heatmapLess", messages.get("heatmap.less"));
        model.addAttribute("heatmapMore", messages.get("heatmap.more"));
        return "dashboard";
    }
}
