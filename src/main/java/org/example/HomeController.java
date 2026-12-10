package org.example;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/todos")
public class HomeController {
    private final TodoStore store;

    public HomeController(TodoStore store) {
        this.store = store;
    }

    @GetMapping
    public List<Todo> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "created") String sort) {
        return store.list(search, status, priority, category, sort);
    }

    @GetMapping("/{id}")
    public Todo get(@PathVariable UUID id) {
        return store.find(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Todo not found"));
    }

    @PostMapping
    public Todo create(@RequestBody TodoRequest request) {
        validate(request);

        Todo todo = new Todo();
        todo.setId(UUID.randomUUID());
        todo.setTitle(request.title().trim());
        todo.setDescription(request.description() == null ? "" : request.description().trim());
        todo.setPriority(normalizePriority(request.priority()));
        todo.setCategory(normalizeCategory(request.category()));
        todo.setDueDate(request.dueDate());
        todo.setCompleted(false);
        todo.setCreatedAt(OffsetDateTime.now());
        todo.setUpdatedAt(todo.getCreatedAt());
        return store.create(todo);
    }

    @PutMapping("/{id}")
    public Todo update(@PathVariable UUID id, @RequestBody TodoRequest request) {
        validate(request);
        Todo existing = store.find(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Todo not found"));

        existing.setTitle(request.title().trim());
        existing.setDescription(request.description() == null ? "" : request.description().trim());
        existing.setPriority(normalizePriority(request.priority()));
        existing.setCategory(normalizeCategory(request.category()));
        existing.setDueDate(request.dueDate());
        existing.setCompleted(request.completed());
        existing.setUpdatedAt(OffsetDateTime.now());
        return store.update(existing);
    }

    @PatchMapping("/{id}/toggle")
    public Todo toggle(@PathVariable UUID id) {
        Todo todo = store.find(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Todo not found"));
        todo.setCompleted(!todo.isCompleted());
        todo.setUpdatedAt(OffsetDateTime.now());
        return store.update(todo);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable UUID id) {
        if (!store.delete(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Todo not found");
        }
    }

    @DeleteMapping("/completed")
    public Map<String, Integer> clearCompleted() {
        int removed = store.deleteCompleted();
        Map<String, Integer> result = new LinkedHashMap<>();
        result.put("removed", removed);
        return result;
    }

    @GetMapping("/stats")
    public Map<String, Object> stats() {
        List<Todo> todos = store.list(null, null, null, null, "created");
        long completed = todos.stream().filter(Todo::isCompleted).count();
        long overdue = todos.stream()
                .filter(todo -> !todo.isCompleted()
                        && todo.getDueDate() != null
                        && todo.getDueDate().isBefore(LocalDate.now()))
                .count();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", todos.size());
        result.put("completed", completed);
        result.put("active", todos.size() - completed);
        result.put("overdue", overdue);
        return Collections.unmodifiableMap(result);
    }

    private void validate(TodoRequest request) {
        if (request == null || request.title() == null || request.title().trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Title is required");
        }
        if (request.title().trim().length() > 120) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Title must be 120 characters or fewer");
        }
    }

    // Intentional SonarQube test smell: nested branches raise cognitive complexity (S3776).
    private int qualityTestScore(TodoRequest request) {
        int score = 0;
        if (request != null) {
            if (request.title() != null) {
                if (request.title().length() > 100) {
                    score += 3;
                } else if (request.title().length() > 50) {
                    score += 2;
                } else {
                    score += 1;
                }
            }
            if (request.priority() != null) {
                if ("high".equalsIgnoreCase(request.priority())) {
                    score += 3;
                } else if ("medium".equalsIgnoreCase(request.priority())) {
                    score += 2;
                }
            }
        }
        return score;
    }

    private String normalizePriority(String priority) {
        if (priority == null) {
            return "medium";
        }
        return List.of("low", "medium", "high").contains(priority.toLowerCase())
                ? priority.toLowerCase()
                : "medium";
    }

    private String normalizeCategory(String category) {
        if (category == null || category.trim().isEmpty()) {
            return "General";
        }
        return category.trim();
    }
}