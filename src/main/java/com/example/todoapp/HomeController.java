package com.example.todoapp;

import java.nio.charset.StandardCharsets;
import java.util.List;

import com.example.todoapp.error.TodoNotFoundException;
import com.example.todoapp.security.TodoUser;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.view.RedirectView;

@Controller
public class HomeController {

    private static final int PAGE_SIZE = 10;

    private final TodoService todoService;
    private final UiMessages messages;
    private final CountdownService countdowns;

    public HomeController(TodoService todoService, UiMessages messages, CountdownService countdowns) {
        this.todoService = todoService;
        this.messages = messages;
        this.countdowns = countdowns;
    }

    @ModelAttribute("priorityOptions")
    public Priority[] priorityOptions() {
        return Priority.values();
    }

    @GetMapping("/")
    public String index() {
        return "redirect:/todos";
    }

    @GetMapping("/login")
    public String login() {
        return "redirect:/todos";
    }

    @GetMapping("/todos")
    public String todos(@RequestParam(name = "keyword", defaultValue = "") String keyword,
            @RequestParam(name = "category", defaultValue = "") String category,
            @RequestParam(name = "order", defaultValue = "asc") String order,
            @RequestParam(name = "sort", defaultValue = "dueDate") String sort,
            @RequestParam(name = "direction", defaultValue = "") String direction,
            @RequestParam(name = "showCompleted", defaultValue = "false") boolean showCompleted,
            @RequestParam(name = "trash", defaultValue = "0") String trashParam,
            @PageableDefault(size = PAGE_SIZE) Pageable pageable, @AuthenticationPrincipal TodoUser user, Model model) {
        boolean trash = "1".equals(trashParam);
        String activeSort = normalizeSort(sort);
        String activeDirection = resolveDirection(activeSort, direction, order);
        Page<Todo> todoPage = todoService.searchPage(user.getId(), keyword, category, order, activeSort, activeDirection,
                showCompleted, trash, PageRequest.of(pageable.getPageNumber(), PAGE_SIZE));
        long offset = todoPage.getPageable().getOffset();
        model.addAttribute("todos", todoPage.getContent());
        model.addAttribute("keyword", keyword);
        model.addAttribute("category", category);
        model.addAttribute("order", order);
        model.addAttribute("sort", activeSort);
        model.addAttribute("direction", activeDirection);
        model.addAttribute("showCompleted", showCompleted);
        model.addAttribute("trash", trash);
        model.addAttribute("todoPage", todoPage);
        model.addAttribute("currentPage", todoPage.getNumber() + 1);
        model.addAttribute("rangeStart", todoPage.hasContent() ? offset + 1 : 0);
        model.addAttribute("rangeEnd", todoPage.hasContent() ? offset + todoPage.getNumberOfElements() : 0);
        if (!trash) model.addAttribute("countdowns", countdowns.pending(user.getId()));
        return "todos";
    }

    @GetMapping("/todos/new")
    public String createForm(Model model) {
        model.addAttribute("todo", new Todo());
        return "create";
    }

    @GetMapping("/todo/archive")
    public String archivePage(Model model) {
        model.addAttribute("todos", todoService.archivedTodos());
        return "archive";
    }

    @PostMapping("/todo/{id}/archive")
    public String archiveTodo(@PathVariable Long id, RedirectAttributes redirect) {
        if (todoService.archive(id)) redirect.addFlashAttribute("message", messages.get("archive.done"));
        return "redirect:/todos";
    }

    @PostMapping("/todo/{id}/unarchive")
    public String unarchiveTodo(@PathVariable Long id, RedirectAttributes redirect) {
        if (todoService.unarchive(id)) redirect.addFlashAttribute("message", messages.get("archive.restored"));
        return "redirect:/todo/archive";
    }

    @PostMapping("/todo/{id}/archive/delete")
    public String permanentlyDeleteArchivedTodo(@PathVariable Long id, RedirectAttributes redirect) {
        if (todoService.permanentlyDeleteArchived(id)) redirect.addFlashAttribute("message", messages.get("archive.deleted"));
        return "redirect:/todo/archive";
    }

    @PostMapping("/todos/confirm")
    public String confirmCreate(@Valid @ModelAttribute Todo todo, BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            return "create";
        }
        return "create-confirm";
    }

    @PostMapping("/todos/new")
    public String backToCreate(@ModelAttribute Todo todo) {
        return "create";
    }

    @PostMapping("/todos")
    public String createTodo(@Valid @ModelAttribute Todo todo, BindingResult bindingResult,
            @AuthenticationPrincipal TodoUser user, RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return "create";
        }
        todoService.create(user.getId(), todo);
        redirectAttributes.addFlashAttribute("message", messages.get("todo.created"));
        return "redirect:/todos";
    }

    @GetMapping("/todos/{id}/edit")
    public String editForm(@PathVariable("id") Long id, Model model) {
        Todo todo = todoService.findById(id);
        if (todo == null) {
            throw new TodoNotFoundException();
        }
        model.addAttribute("todo", todo);
        return "edit";
    }

    @PostMapping("/todo/{id}/duplicate")
    @PreAuthorize("@todoSecurityService.isOwner(#id, principal)")
    public String duplicateTodo(@PathVariable Long id,
            @RequestParam(name = "includeSubtasks", defaultValue = "false") boolean includeSubtasks,
            RedirectAttributes redirectAttributes) {
        Long copyId = todoService.duplicate(id, includeSubtasks);
        redirectAttributes.addAttribute("id", copyId);
        return "redirect:/todos/{id}";
    }

    @PostMapping("/todos/{id}/confirm")
    @PreAuthorize("@todoSecurityService.isOwner(#id, principal)")
    public String confirmEdit(@PathVariable("id") Long id, @Valid @ModelAttribute Todo todo,
            BindingResult bindingResult) {
        todo.setId(id);
        if (bindingResult.hasErrors()) {
            return "edit";
        }
        return "edit-confirm";
    }

    @PostMapping("/todos/{id}/edit")
    @PreAuthorize("@todoSecurityService.isOwner(#id, principal)")
    public String backToEdit(@PathVariable("id") Long id, @ModelAttribute Todo todo) {
        todo.setId(id);
        return "edit";
    }

    @PostMapping("/todos/{id}")
    @PreAuthorize("@todoSecurityService.isOwner(#id, principal)")
    public String updateTodo(@PathVariable("id") Long id, @Valid @ModelAttribute Todo todo, BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {
        todo.setId(id);
        if (bindingResult.hasErrors()) {
            return "edit";
        }
        todoService.update(id, todo);
        redirectAttributes.addFlashAttribute("message", messages.get("todo.saved"));
        return "redirect:/todos";
    }

    @GetMapping("/todos/{id}/delete")
    public String deleteConfirm(@PathVariable("id") Long id, Model model) {
        Todo todo = todoService.findById(id);
        if (todo == null) {
            throw new TodoNotFoundException();
        }
        model.addAttribute("todo", todo);
        return "delete";
    }

    @PostMapping("/todos/{id}/delete")
    public RedirectView deleteFromConfirmationPage(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        return deleteTodo(id, redirectAttributes);
    }

    @DeleteMapping("/todos/{id}")
    public RedirectView deleteTodo(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        todoService.delete(id);
        redirectAttributes.addFlashAttribute("message", messages.get("todo.deleted"));
        RedirectView redirect = new RedirectView("/todos", true);
        redirect.setStatusCode(HttpStatus.SEE_OTHER);
        return redirect;
    }

    @PostMapping("/todo/bulk-delete")
    public String bulkDelete(
            @RequestParam(name = "selectedIds", required = false) List<Long> ids,
            @RequestParam(name = "keyword", defaultValue = "") String keyword,
            @RequestParam(name = "category", defaultValue = "") String category,
            @RequestParam(name = "order", defaultValue = "asc") String order,
            @RequestParam(name = "sort", defaultValue = "dueDate") String sort,
            @RequestParam(name = "direction", defaultValue = "") String direction,
            @RequestParam(name = "showCompleted", defaultValue = "false") boolean showCompleted,
            @RequestParam(name = "page", defaultValue = "1") int page,
            RedirectAttributes redirectAttributes) {
        int deleted = todoService.bulkDelete(ids);
        String activeSort = normalizeSort(sort);
        redirectAttributes.addFlashAttribute("message",
                deleted == 0 ? messages.get("todo.noneDeleted") : messages.get("todo.bulkDeleted", deleted));
        redirectAttributes.addAttribute("keyword", keyword);
        redirectAttributes.addAttribute("category", category);
        redirectAttributes.addAttribute("order", order);
        redirectAttributes.addAttribute("sort", activeSort);
        redirectAttributes.addAttribute("direction", resolveDirection(activeSort, direction, order));
        redirectAttributes.addAttribute("showCompleted", showCompleted);
        redirectAttributes.addAttribute("page", page);
        return "redirect:/todos";
    }

    @PostMapping("/todo/bulk-status")
    public String bulkStatus(
            @RequestParam(name = "selectedIds", required = false) List<Long> selectedIds,
            @RequestParam boolean newStatus,
            @RequestParam(name = "keyword", defaultValue = "") String keyword,
            @RequestParam(name = "category", defaultValue = "") String category,
            @RequestParam(name = "order", defaultValue = "asc") String order,
            @RequestParam(name = "sort", defaultValue = "dueDate") String sort,
            @RequestParam(name = "direction", defaultValue = "") String direction,
            @RequestParam(name = "showCompleted", defaultValue = "false") boolean showCompleted,
            @RequestParam(name = "page", defaultValue = "1") int page,
            RedirectAttributes redirectAttributes) {
        int changed = todoService.bulkUpdateCompletion(selectedIds, newStatus);
        String activeSort = normalizeSort(sort);
        redirectAttributes.addFlashAttribute("message", messages.get("todo.bulkStatusChanged", changed,
                messages.get(newStatus ? "todo.completed" : "todo.incomplete")));
        redirectAttributes.addAttribute("keyword", keyword);
        redirectAttributes.addAttribute("category", category);
        redirectAttributes.addAttribute("order", order);
        redirectAttributes.addAttribute("sort", activeSort);
        redirectAttributes.addAttribute("direction", resolveDirection(activeSort, direction, order));
        redirectAttributes.addAttribute("showCompleted", showCompleted);
        redirectAttributes.addAttribute("page", page);
        return "redirect:/todos";
    }

    @PostMapping("/todos/{id}/restore")
    public String restoreTodo(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        if (todoService.restore(id)) {
            redirectAttributes.addFlashAttribute("message", messages.get("todo.restored"));
        }
        return "redirect:/todos?trash=1&showCompleted=true";
    }

    @PostMapping("/todos/{id}/pin")
    public String togglePinned(@PathVariable("id") Long id,
            @RequestParam(name = "keyword", defaultValue = "") String keyword,
            @RequestParam(name = "category", defaultValue = "") String category,
            @RequestParam(name = "order", defaultValue = "asc") String order,
            @RequestParam(name = "sort", defaultValue = "dueDate") String sort,
            @RequestParam(name = "direction", defaultValue = "") String direction,
            @RequestParam(name = "showCompleted", defaultValue = "false") boolean showCompleted,
            @RequestParam(name = "trash", defaultValue = "0") String trash,
            @RequestParam(name = "page", defaultValue = "1") int page,
            RedirectAttributes redirectAttributes) {
        todoService.togglePinned(id);
        redirectAttributes.addAttribute("keyword", keyword);
        redirectAttributes.addAttribute("category", category);
        redirectAttributes.addAttribute("order", order);
        String activeSort = normalizeSort(sort);
        redirectAttributes.addAttribute("sort", activeSort);
        redirectAttributes.addAttribute("direction", resolveDirection(activeSort, direction, order));
        redirectAttributes.addAttribute("showCompleted", showCompleted);
        redirectAttributes.addAttribute("trash", trash);
        redirectAttributes.addAttribute("page", page);
        return "redirect:/todos";
    }

    @GetMapping("/api/todos.csv")
    public ResponseEntity<byte[]> exportTodosCsv(
            @RequestParam(name = "keyword", defaultValue = "") String keyword,
            @RequestParam(name = "category", defaultValue = "") String category,
            @RequestParam(name = "order", defaultValue = "asc") String order,
            @RequestParam(name = "sort", defaultValue = "dueDate") String sort,
            @RequestParam(name = "direction", defaultValue = "") String direction,
            @RequestParam(name = "showCompleted", defaultValue = "false") boolean showCompleted,
            @RequestParam(name = "trash", defaultValue = "0") String trashParam,
            @AuthenticationPrincipal TodoUser user) {
        boolean trash = "1".equals(trashParam);
        String activeSort = normalizeSort(sort);
        List<Todo> todos = todoService.searchForCsv(user.getId(), keyword, category, order, activeSort,
                resolveDirection(activeSort, direction, order), showCompleted, trash);
        StringBuilder csv = new StringBuilder("\uFEFF");
        if (trash) {
            appendCsvRow(csv, messages.get("todo.title"), messages.get("todo.category"), messages.get("todo.priority"),
                    messages.get("todo.dueDate"), messages.get("todo.status"), messages.get("todo.createdAt"));
        } else {
            appendCsvRow(csv, messages.get("todo.title"), messages.get("todo.pinned"), messages.get("todo.category"),
                    messages.get("todo.priority"), messages.get("todo.dueDate"), messages.get("todo.status"),
                    messages.get("todo.createdAt"));
        }
        for (Todo todo : todos) {
            Priority todoPriority = todo.getPriority();
            String priority = todoPriority == null ? ""
                    : messages.get("priority." + todoPriority.name()) + (todoPriority.isHigh() ? " ★" : "");
            String status = Boolean.TRUE.equals(todo.getCompleted())
                    ? messages.get("todo.completed") + (todo.getCompletedAt() == null ? "" : " " + todo.getCompletedAt().toLocalDate())
                    : messages.get("todo.incomplete");
            String createdDate = todo.getCreatedAt() == null ? "" : todo.getCreatedAt().toLocalDate().toString();
            if (trash) {
                appendCsvRow(csv,
                        todo.getTitle(),
                        messages.category(todo.getCategory()),
                        priority,
                        todo.getDueDate() == null ? "" : todo.getDueDate().toString(),
                        status,
                        createdDate);
            } else {
                appendCsvRow(csv,
                        todo.getTitle(),
                        Boolean.TRUE.equals(todo.getPinned()) ? messages.get("todo.marked") : "",
                        messages.category(todo.getCategory()),
                        priority,
                        todo.getDueDate() == null ? "" : todo.getDueDate().toString(),
                        status,
                        createdDate);
            }
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("text/csv; charset=UTF-8"));
        headers.set(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"todos.csv\"");
        return ResponseEntity.ok().headers(headers).body(csv.toString().getBytes(StandardCharsets.UTF_8));
    }

    private static String normalizeSort(String sort) {
        return switch (sort) {
            case "createdAt", "title", "completed", "category", "priority" -> sort;
            default -> "dueDate";
        };
    }

    private static String resolveDirection(String sort, String direction, String order) {
        String requestedDirection = "dueDate".equals(sort) && direction.isEmpty() ? order : direction;
        return "desc".equals(requestedDirection) ? "desc" : "asc";
    }

    private void appendCsvRow(StringBuilder csv, String... values) {
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                csv.append(',');
            }
            String value = values[i] == null ? "" : values[i];
            String leading = value.stripLeading();
            if (!leading.isEmpty() && "=+-@".indexOf(leading.charAt(0)) >= 0) {
                value = "'" + value;
            }
            csv.append('"').append(value.replace("\"", "\"\"")).append('"');
        }
        csv.append("\r\n");
    }
}
