package com.example.todoapp;

import java.io.IOException;

import com.example.todoapp.security.TodoUser;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ExportController {
    private final ExportService exports;
    public ExportController(ExportService exports) { this.exports = exports; }

    @GetMapping("/export/excel")
    public ResponseEntity<byte[]> excel(@AuthenticationPrincipal TodoUser user,
            @RequestParam(defaultValue = "") String keyword, @RequestParam(defaultValue = "") String category,
            @RequestParam(defaultValue = "asc") String order, @RequestParam(defaultValue = "dueDate") String sort,
            @RequestParam(defaultValue = "") String direction, @RequestParam(defaultValue = "false") boolean showCompleted,
            @RequestParam(defaultValue = "0") String trash) throws IOException {
        byte[] file = exports.excel(user.getId(), keyword, category, order, sort, direction, showCompleted, "1".equals(trash));
        return download(file, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "xlsx");
    }

    @GetMapping("/export/pdf")
    public ResponseEntity<byte[]> pdf(@AuthenticationPrincipal TodoUser user,
            @RequestParam(defaultValue = "") String keyword, @RequestParam(defaultValue = "") String category,
            @RequestParam(defaultValue = "asc") String order, @RequestParam(defaultValue = "dueDate") String sort,
            @RequestParam(defaultValue = "") String direction, @RequestParam(defaultValue = "false") boolean showCompleted,
            @RequestParam(defaultValue = "0") String trash) throws IOException {
        byte[] file = exports.pdf(user.getId(), keyword, category, order, sort, direction, showCompleted, "1".equals(trash));
        return download(file, MediaType.APPLICATION_PDF_VALUE, "pdf");
    }

    private static ResponseEntity<byte[]> download(byte[] file, String mediaType, String extension) {
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(mediaType))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"todos_" + ExportService.fileDate() + "." + extension + "\"")
                .contentLength(file.length).body(file);
    }
}
