package org.example;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class HomeControllerTest {
    @TempDir
    Path tempDir;

    private HomeController controller;

    @BeforeEach
    void setUp() {
        TodoStore store = new TodoStore(new ObjectMapper(), tempDir.resolve("todos.json").toString());
        store.load();
        controller = new HomeController(store);
    }

    @Test
    void createsTodoWithTrimmedTextAndDefaults() {
        Todo created = controller.create(new TodoRequest(
                "  Draft a plan  ", "  Details  ", null, null, null, false));

        assertEquals("Draft a plan", created.getTitle());
        assertEquals("Details", created.getDescription());
        assertEquals("medium", created.getPriority());
        assertEquals("General", created.getCategory());
        assertFalse(created.isCompleted());
    }

    @Test
    void rejectsBlankTitles() {
        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> controller.create(new TodoRequest("  ", "", null, null, null, false)));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
    }

    @Test
    void updatesAndTogglesTodoCompletion() {
        Todo created = controller.create(new TodoRequest(
                "Original", "", "low", "Work", null, false));

        Todo updated = controller.update(created.getId(), new TodoRequest(
                "Revised", "Details", "high", "Planning", null, true));

        assertEquals("Revised", updated.getTitle());
        assertTrue(updated.isCompleted());
        assertFalse(controller.toggle(created.getId()).isCompleted());
        assertEquals(created.getId(), controller.get(created.getId()).getId());
    }

    @Test
    void listsFiltersAndReportsStatsThenDeletesCompletedTodos() {
        controller.create(new TodoRequest(
                "Overdue active", "", "high", "Work", LocalDate.now().minusDays(1), false));
        Todo completed = controller.create(new TodoRequest(
                "Completed", "", "low", "Personal", null, false));
        controller.update(completed.getId(), new TodoRequest(
                "Completed", "", "low", "Personal", null, true));

        List<Todo> active = controller.list(null, "active", "all", "all", "title");
        Map<String, Object> stats = controller.stats();

        assertEquals(1, active.size());
        assertEquals(2, stats.get("total"));
        assertEquals(1L, stats.get("completed"));
        assertEquals(1L, stats.get("active"));
        assertEquals(1L, stats.get("overdue"));
        assertEquals(1, controller.clearCompleted().get("removed"));

        controller.delete(active.get(0).getId());
        assertTrue(controller.list(null, "all", "all", "all", "created").isEmpty());
    }
}
