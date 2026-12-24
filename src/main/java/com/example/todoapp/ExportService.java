package com.example.todoapp;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

import com.example.todoapp.api.TodoDto;
import com.example.todoapp.security.TodoUser;
import com.itextpdf.io.font.PdfEncodings;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.UnitValue;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

@Service
public class ExportService {
    private final TodoService todos;
    private final UiMessages messages;

    public ExportService(TodoService todos, UiMessages messages) {
        this.todos = todos;
        this.messages = messages;
    }

    @PreAuthorize("#userId == principal.id")
    public byte[] excel(long userId, String keyword, String category, String order, String sort,
            String direction, boolean showCompleted, boolean trash) throws IOException {
        List<Todo> items = todos.searchForCsv(userId, keyword, category, order, sort, direction, showCompleted, trash);
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            var sheet = workbook.createSheet("Todos");
            CellStyle header = workbook.createCellStyle();
            header.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            header.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            var headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            header.setFont(headerFont);
            String[] labels = {messages.get("todo.title"), messages.get("todo.category"), messages.get("todo.priority"),
                    messages.get("todo.dueDate"), messages.get("todo.status"), messages.get("todo.createdAt")};
            var headerRow = sheet.createRow(0);
            for (int i = 0; i < labels.length; i++) {
                var cell = headerRow.createCell(i);
                cell.setCellValue(labels[i]);
                cell.setCellStyle(header);
            }
            int rowIndex = 1;
            for (Todo todo : items) {
                var row = sheet.createRow(rowIndex++);
                row.createCell(0).setCellValue(todo.getTitle());
                row.createCell(1).setCellValue(messages.category(todo.getCategory()));
                row.createCell(2).setCellValue(todo.getPriority() == null ? "" : messages.get("priority." + todo.getPriority().name()));
                row.createCell(3).setCellValue(todo.getDueDate() == null ? "" : todo.getDueDate().toString());
                row.createCell(4).setCellValue(Boolean.TRUE.equals(todo.getCompleted()) ? messages.get("todo.completed") : messages.get("todo.incomplete"));
                row.createCell(5).setCellValue(todo.getCreatedAt() == null ? "" : todo.getCreatedAt().toLocalDate().toString());
            }
            for (int i = 0; i < labels.length; i++) sheet.autoSizeColumn(i);
            workbook.write(output);
            return output.toByteArray();
        }
    }

    @PreAuthorize("#userId == principal.id")
    public byte[] pdf(long userId, String keyword, String category, String order, String sort,
            String direction, boolean showCompleted, boolean trash) throws IOException {
        List<Todo> items = todos.searchForCsv(userId, keyword, category, order, sort, direction, showCompleted, trash);
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            PdfFont font = PdfFontFactory.createFont(new ClassPathResource("fonts/NotoSansJP-Regular.otf").getContentAsByteArray(),
                    PdfEncodings.IDENTITY_H, PdfFontFactory.EmbeddingStrategy.FORCE_EMBEDDED);
            PdfDocument pdf = new PdfDocument(new PdfWriter(output));
            try (Document document = new Document(pdf)) {
                document.setFont(font);
                document.add(new Paragraph(messages.get("todos.list")).setFontSize(16));
                Table table = new Table(UnitValue.createPercentArray(new float[] {3, 2, 2, 2, 2, 2})).useAllAvailableWidth();
                String[] labels = {messages.get("todo.title"), messages.get("todo.category"), messages.get("todo.priority"),
                        messages.get("todo.dueDate"), messages.get("todo.status"), messages.get("todo.createdAt")};
                for (String label : labels) table.addHeaderCell(label);
                for (Todo todo : items) {
                    table.addCell(safe(todo.getTitle()));
                    table.addCell(safe(messages.category(todo.getCategory())));
                    table.addCell(todo.getPriority() == null ? "" : messages.get("priority." + todo.getPriority().name()));
                    table.addCell(todo.getDueDate() == null ? "" : todo.getDueDate().toString());
                    table.addCell(Boolean.TRUE.equals(todo.getCompleted()) ? messages.get("todo.completed") : messages.get("todo.incomplete"));
                    table.addCell(todo.getCreatedAt() == null ? "" : todo.getCreatedAt().toLocalDate().toString());
                }
                document.add(table);
            }
            return output.toByteArray();
        }
    }

    public static String fileDate() { return LocalDate.now().toString(); }
    private static String safe(String value) { return value == null ? "" : value; }
}
