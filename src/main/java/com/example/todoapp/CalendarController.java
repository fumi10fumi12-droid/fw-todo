package com.example.todoapp;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class CalendarController {

    @GetMapping("/calendar")
    public String calendar(
            @RequestParam(name = "year", required = false) Integer year,
            @RequestParam(name = "month", required = false) Integer month,
            Model model) {
        LocalDate today = LocalDate.now();
        int displayYear = year == null ? today.getYear() : year;
        int displayMonth = month == null ? today.getMonthValue() : month;
        YearMonth targetMonth = YearMonth.of(displayYear, displayMonth);
        LocalDate firstDate = targetMonth.atDay(1);
        LocalDate lastDate = targetMonth.atEndOfMonth();

        List<LocalDate> days = new ArrayList<>();
        int leadingBlanks = firstDate.getDayOfWeek().getValue() % 7;
        for (int i = 0; i < leadingBlanks; i++) {
            days.add(null);
        }
        for (int day = 1; day <= targetMonth.lengthOfMonth(); day++) {
            days.add(targetMonth.atDay(day));
        }
        while (days.size() % 7 != 0) {
            days.add(null);
        }

        List<List<LocalDate>> weeks = new ArrayList<>();
        for (int i = 0; i < days.size(); i += 7) {
            weeks.add(new ArrayList<>(days.subList(i, i + 7)));
        }

        YearMonth previous = targetMonth.minusMonths(1);
        YearMonth next = targetMonth.plusMonths(1);
        model.addAttribute("year", displayYear);
        model.addAttribute("month", displayMonth);
        model.addAttribute("firstDate", firstDate);
        model.addAttribute("lastDate", lastDate);
        model.addAttribute("weeks", weeks);
        model.addAttribute("weekdays", List.of("日", "月", "火", "水", "木", "金", "土"));
        model.addAttribute("previousYear", previous.getYear());
        model.addAttribute("previousMonth", previous.getMonthValue());
        model.addAttribute("nextYear", next.getYear());
        model.addAttribute("nextMonth", next.getMonthValue());
        return "calendar";
    }
}
