package com.example.todoapp;

import java.util.List;
import java.util.Set;

import com.example.todoapp.security.TodoUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class ActivityController {
    private static final Set<String> ACTIONS = Set.of("CREATE", "COMPLETE", "UPDATE", "DELETE");
    private final ActivityMapper activities;
    public ActivityController(ActivityMapper activities) { this.activities = activities; }

    @GetMapping("/activity")
    public String activity(@RequestParam(name = "action", defaultValue = "") String action,
            @AuthenticationPrincipal TodoUser user, Model model) {
        String filter = ACTIONS.contains(action) ? action : "";
        model.addAttribute("activities", activities.findRecent(user.getId(), filter));
        model.addAttribute("action", filter);
        model.addAttribute("actions", List.of("CREATE", "COMPLETE", "UPDATE", "DELETE"));
        return "activity";
    }
}
