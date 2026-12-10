package org.example;

import java.time.LocalDate;

public record TodoRequest(
        String title,
        String description,
        String priority,
        String category,
        LocalDate dueDate,
        boolean completed) {
}
