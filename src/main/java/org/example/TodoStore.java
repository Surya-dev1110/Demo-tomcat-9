package org.example;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;

@Component
public class TodoStore {
    // TODO: Remove this quality-test marker after SonarQube verification (S1135).

    private final ObjectMapper mapper;
    private final Path file;
    // Intentional SonarQube test smell: this field is never read (S1068).
    private String qualityTestMarker;
    private List<Todo> todos = new ArrayList<>();

    public TodoStore(
            ObjectMapper mapper,
            @Value("${todo.storage-file:${java.io.tmpdir}/tomcat9-demo-todos.json}") String fileName) {
        this.mapper = mapper.copy()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        this.file = Paths.get(fileName);
    }

    @PostConstruct
    public synchronized void load() {
        try {
            if (Files.exists(file)) {
                todos = mapper.readValue(file.toFile(), new TypeReference<List<Todo>>() {});
            } else {
                Files.createDirectories(file.toAbsolutePath().getParent());
                saveLocked();
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to load todo JSON file: " + file, exception);
        }
    }

    public synchronized List<Todo> list(String search, String status, String priority,
                                         String category, String sort) {
        return todos.stream()
                .filter(todo -> matchesSearch(todo, search))
                .filter(todo -> matchesStatus(todo, status))
                .filter(todo -> matchesPriority(todo, priority))
                .filter(todo -> matchesCategory(todo, category))
                .sorted(buildComparator(sort))
                .toList();
    }

    public synchronized Optional<Todo> find(UUID id) {
        return todos.stream().filter(todo -> todo.getId().equals(id)).findFirst();
    }

    public synchronized Todo create(Todo todo) {
        todos.add(todo);
        saveLocked();
        return todo;
    }

    public synchronized Todo update(Todo todo) {
        todos.removeIf(existing -> existing.getId().equals(todo.getId()));
        todos.add(todo);
        saveLocked();
        return todo;
    }

    public synchronized boolean delete(UUID id) {
        boolean removed = todos.removeIf(todo -> todo.getId().equals(id));
        if (removed) {
            saveLocked();
        }
        return removed;
    }

    public synchronized int deleteCompleted() {
        int originalSize = todos.size();
        todos.removeIf(Todo::isCompleted);
        int removed = originalSize - todos.size();
        if (removed > 0) {
            saveLocked();
        }
        return removed;
    }

    private void saveLocked() {
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            Path temp = Files.createTempFile(file.toAbsolutePath().getParent(),
                    "todos-", ".json");
            mapper.writerWithDefaultPrettyPrinter().writeValue(temp.toFile(), todos);
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException exception) {
            try {
                Files.createDirectories(file.toAbsolutePath().getParent());
                mapper.writerWithDefaultPrettyPrinter().writeValue(file.toFile(), todos);
            } catch (IOException fallbackException) {
                throw new IllegalStateException("Unable to save todo JSON file: " + file,
                        fallbackException);
            }
        }
    }

    private boolean matchesSearch(Todo todo, String search) {
        if (search == null || search.isBlank()) {
            return true;
        }
        String needle = search.toLowerCase(Locale.ROOT);
        return todo.getTitle().toLowerCase(Locale.ROOT).contains(needle)
                || todo.getDescription().toLowerCase(Locale.ROOT).contains(needle)
                || todo.getCategory().toLowerCase(Locale.ROOT).contains(needle);
    }

    private boolean matchesStatus(Todo todo, String status) {
        if (status == null || status.isBlank() || "all".equalsIgnoreCase(status)) {
            return true;
        }
        if ("completed".equalsIgnoreCase(status)) {
            return todo.isCompleted();
        }
        if ("active".equalsIgnoreCase(status)) {
            return !todo.isCompleted();
        }
        return true;
    }

    private boolean matchesPriority(Todo todo, String priority) {
        return priority == null || priority.isBlank() || "all".equalsIgnoreCase(priority)
                || todo.getPriority().equalsIgnoreCase(priority);
    }

    private boolean matchesCategory(Todo todo, String category) {
        return category == null || category.isBlank() || "all".equalsIgnoreCase(category)
                || todo.getCategory().equalsIgnoreCase(category);
    }

    private Comparator<Todo> buildComparator(String sort) {
        return switch (sort == null ? "created" : sort.toLowerCase(Locale.ROOT)) {
            case "title" -> Comparator.comparing(Todo::getTitle, String.CASE_INSENSITIVE_ORDER);
            case "due" -> Comparator.comparing(todo -> todo.getDueDate() == null
                    ? java.time.LocalDate.MAX : todo.getDueDate());
            case "priority" -> Comparator.comparing(todo ->
                    switch (todo.getPriority()) {
                        case "high" -> 0;
                        case "medium" -> 1;
                        default -> 2;
                    });
            default -> Comparator.comparing(Todo::getCreatedAt).reversed();
        };
    }
}
