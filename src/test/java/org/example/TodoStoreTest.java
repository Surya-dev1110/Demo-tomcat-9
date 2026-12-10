package org.example;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TodoStoreTest {
    @TempDir
    Path tempDir;

    private TodoStore store;
    private Path jsonFile;

    @BeforeEach
    void setUp() {
        jsonFile = tempDir.resolve("todos.json");
        store = new TodoStore(new ObjectMapper(), jsonFile.toString());
        store.load();
    }

    @Test
    void persistsTodosAndLoadsThemAgain() {
        Todo todo = createTodo("Write release notes", "Work", "high", false);
        store.create(todo);

        TodoStore reloadedStore = new TodoStore(new ObjectMapper(), jsonFile.toString());
        reloadedStore.load();

        assertEquals(todo.getTitle(), reloadedStore.find(todo.getId()).orElseThrow().getTitle());
        assertTrue(jsonFile.toFile().exists());
    }

    @Test
    void filtersTodosAndSortsByTitle() {
        Todo match = createTodo("Write report", "Work", "high", true);
        Todo other = createTodo("Read book", "Personal", "low", false);
        store.create(other);
        store.create(match);

        List<Todo> result = store.list("write", "completed", "high", "work", "title");

        assertEquals(List.of(match), result);
    }

    @Test
    void deletesCompletedTodosAndReturnsWhetherAnIdWasRemoved() {
        Todo completed = createTodo("Finished", "Work", "low", true);
        Todo active = createTodo("Still working", "Work", "medium", false);
        store.create(completed);
        store.create(active);

        assertEquals(1, store.deleteCompleted());
        assertFalse(store.find(completed.getId()).isPresent());
        assertTrue(store.find(active.getId()).isPresent());
        assertFalse(store.delete(UUID.randomUUID()));
        assertTrue(store.delete(active.getId()));
        assertEquals(0, store.deleteCompleted());
    }

    private Todo createTodo(String title, String category, String priority, boolean completed) {
        Todo todo = new Todo();
        todo.setId(UUID.randomUUID());
        todo.setTitle(title);
        todo.setDescription("Details for " + title);
        todo.setCategory(category);
        todo.setPriority(priority);
        todo.setDueDate(LocalDate.of(2026, 12, 20));
        todo.setCompleted(completed);
        todo.setCreatedAt(OffsetDateTime.parse("2026-12-10T12:00:00Z"));
        todo.setUpdatedAt(todo.getCreatedAt());
        return todo;
    }
}
