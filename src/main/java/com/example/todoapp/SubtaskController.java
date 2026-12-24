package com.example.todoapp;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class SubtaskController {

    private final TodoService todoService;

    public SubtaskController(TodoService todoService) {
        this.todoService = todoService;
    }

    @GetMapping("/todos/{parentId}")
    public String detail(@PathVariable Long parentId, Model model) {
        model.addAttribute("subtaskForm", new SubtaskForm());
        return renderDetail(parentId, model);
    }

    @PostMapping("/todo/{parentId}/subtasks")
    public String add(@PathVariable Long parentId, @Valid @ModelAttribute("subtaskForm") SubtaskForm form,
            BindingResult errors, Model model, RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            return renderDetail(parentId, model);
        }
        todoService.addSubtask(parentId, form.getTitle());
        return redirectToDetail(parentId, redirect);
    }

    @PostMapping("/todo/{parentId}/subtasks/{subtaskId}/toggle")
    public String toggle(@PathVariable Long parentId, @PathVariable Long subtaskId, RedirectAttributes redirect) {
        todoService.toggleSubtask(parentId, subtaskId);
        return redirectToDetail(parentId, redirect);
    }

    @PostMapping("/todo/{parentId}/subtasks/{subtaskId}/delete")
    public String delete(@PathVariable Long parentId, @PathVariable Long subtaskId, RedirectAttributes redirect) {
        todoService.deleteSubtask(parentId, subtaskId);
        return redirectToDetail(parentId, redirect);
    }

    private String renderDetail(Long parentId, Model model) {
        Todo parent = todoService.findWithSubtasks(parentId);
        model.addAttribute("todo", parent);
        model.addAttribute("progress", SubtaskProgress.from(parent.getSubtasks()));
        return "todo-detail";
    }

    private static String redirectToDetail(Long parentId, RedirectAttributes redirect) {
        redirect.addAttribute("parentId", parentId);
        return "redirect:/todos/{parentId}";
    }

    @Getter
    @Setter
    public static class SubtaskForm {
        @NotBlank(message = "{validation.subtask.title.required}")
        @Size(max = 255, message = "{validation.subtask.title.size}")
        private String title;
    }
}
