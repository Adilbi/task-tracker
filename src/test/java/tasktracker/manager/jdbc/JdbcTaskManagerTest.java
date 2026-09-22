package tasktracker.manager.jdbc;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tasktracker.Epic;
import tasktracker.Status;
import tasktracker.Subtask;
import tasktracker.Task;
import tasktracker.manager.InMemoryHistoryManager;
import tasktracker.manager.TaskManager;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Интеграционный тест против реального PostgreSQL. Требует БД, поднятую по
 * данным DbConfig.fromEnvironmentOrDefaults() (см. README) и применённую
 * src/main/resources/schema.sql. Если подключиться не удалось - тесты
 * помечаются как skipped, а не падают, чтобы `mvn test` работал и без Postgres.
 */
class JdbcTaskManagerTest {

    private static ConnectionManager connectionManager;
    private TaskManager taskManager;

    @BeforeAll
    static void checkDatabaseIsReachable() {
        connectionManager = new ConnectionManager(DbConfig.fromEnvironmentOrDefaults());
        try (Connection ignored = connectionManager.getConnection()) {
            // подключились - можно запускать тесты
        } catch (DataAccessException | SQLException e) {
            Assumptions.abort("PostgreSQL недоступен, пропускаем JdbcTaskManagerTest: " + e.getMessage());
        }
    }

    @BeforeEach
    void setUp() throws SQLException {
        try (Connection connection = connectionManager.getConnection();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("DELETE FROM tasks");
        }
        taskManager = new JdbcTaskManager(connectionManager, new InMemoryHistoryManager());
    }

    @AfterEach
    void tearDown() throws SQLException {
        try (Connection connection = connectionManager.getConnection();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("DELETE FROM tasks");
        }
    }

    @Test
    void createAndReadTaskRoundTrips() {
        Task task = new Task("title", "desc");
        taskManager.createTask(task);

        Task loaded = taskManager.getTaskById(task.getId());

        assertEquals(task.getTitle(), loaded.getTitle());
        assertEquals(task.getDescription(), loaded.getDescription());
        assertEquals(Status.NEW, loaded.getStatus());
    }

    @Test
    void deletingTaskMakesItUnreachable() {
        Task task = new Task("title", "desc");
        taskManager.createTask(task);

        boolean removed = taskManager.removeTaskById(task.getId());

        assertTrue(removed);
        assertNull(taskManager.getTaskById(task.getId()));
    }

    @Test
    void epicStatusIsRecalculatedInDatabaseAfterSubtaskUpdate() {
        Epic epic = new Epic("epic", "desc");
        taskManager.createEpic(epic);
        Subtask subtask = new Subtask("sub", "desc", epic);
        taskManager.createSubtask(subtask);

        subtask.setStatus(Status.DONE);
        taskManager.updateSubtask(subtask);

        Epic reloaded = taskManager.getEpicById(epic.getId());
        assertEquals(Status.DONE, reloaded.getStatus());
    }

    @Test
    void removingEpicCascadesToSubtasksViaForeignKey() {
        Epic epic = new Epic("epic", "desc");
        taskManager.createEpic(epic);
        Subtask subtask = new Subtask("sub", "desc", epic);
        taskManager.createSubtask(subtask);

        taskManager.removeEpicById(epic.getId());

        assertTrue(taskManager.getAllSubtasks().isEmpty());
    }
}