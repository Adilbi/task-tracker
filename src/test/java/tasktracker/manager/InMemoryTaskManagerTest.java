package tasktracker.manager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tasktracker.Epic;
import tasktracker.Status;
import tasktracker.Subtask;
import tasktracker.Task;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryTaskManagerTest {

    private TaskManager taskManager;

    @BeforeEach
    void setUp() {
        taskManager = new InMemoryTaskManager();
    }

    @Test
    void createTaskAssignsIncrementingIds() {
        Task first = new Task("first", "desc");
        Task second = new Task("second", "desc");

        taskManager.createTask(first);
        taskManager.createTask(second);

        assertEquals(1, first.getId());
        assertEquals(2, second.getId());
    }

    @Test
    void getTaskByIdAddsTaskToHistory() {
        Task task = new Task("title", "desc");
        taskManager.createTask(task);

        taskManager.getTaskById(task.getId());

        assertEquals(List.of(task), taskManager.getHistory());
    }

    @Test
    void getUnknownTaskReturnsNullAndDoesNotTouchHistory() {
        assertNull(taskManager.getTaskById(42));
        assertTrue(taskManager.getHistory().isEmpty());
    }

    @Test
    void epicStatusIsNewWhenThereAreNoSubtasks() {
        Epic epic = new Epic("epic", "desc");
        taskManager.createEpic(epic);
        assertEquals(Status.NEW, epic.getStatus());
    }

    @Test
    void epicStatusBecomesDoneOnlyWhenAllSubtasksAreDone() {
        Epic epic = new Epic("epic", "desc");
        taskManager.createEpic(epic);

        Subtask first = new Subtask("s1", "desc", epic);
        Subtask second = new Subtask("s2", "desc", epic);
        taskManager.createSubtask(first);
        taskManager.createSubtask(second);
        assertEquals(Status.NEW, epic.getStatus());

        first.setStatus(Status.DONE);
        assertEquals(Status.IN_PROGRESS, epic.getStatus());

        second.setStatus(Status.DONE);
        assertEquals(Status.DONE, epic.getStatus());
    }

    @Test
    void removingEpicCascadesToItsSubtasksAndHistory() {
        Epic epic = new Epic("epic", "desc");
        taskManager.createEpic(epic);
        Subtask subtask = new Subtask("sub", "desc", epic);
        taskManager.createSubtask(subtask);

        taskManager.getEpicById(epic.getId());
        taskManager.getSubtaskById(subtask.getId());

        boolean removed = taskManager.removeEpicById(epic.getId());

        assertTrue(removed);
        assertTrue(taskManager.getAllSubtasks().isEmpty());
        assertTrue(taskManager.getHistory().isEmpty());
    }

    @Test
    void removingUnknownEpicReturnsFalse() {
        assertFalse(taskManager.removeEpicById(999));
    }

    @Test
    void updatingUnknownTaskThrows() {
        Task ghost = new Task("ghost", "desc");
        ghost.setId(999);
        assertThrows(TaskNotFoundException.class, () -> taskManager.updateTask(ghost));
    }

    @Test
    void clearAllStorageAlsoClearsHistory() {
        Task task = new Task("title", "desc");
        taskManager.createTask(task);
        taskManager.getTaskById(task.getId());

        taskManager.clearAllStorage();

        assertTrue(taskManager.getAllTasks().isEmpty());
        assertTrue(taskManager.getHistory().isEmpty());
    }

    @Test
    void getSubtasksForEpicReturnsOnlyItsOwnSubtasks() {
        Epic epicA = new Epic("A", "desc");
        Epic epicB = new Epic("B", "desc");
        taskManager.createEpic(epicA);
        taskManager.createEpic(epicB);

        Subtask subtaskA = new Subtask("a1", "desc", epicA);
        Subtask subtaskB = new Subtask("b1", "desc", epicB);
        taskManager.createSubtask(subtaskA);
        taskManager.createSubtask(subtaskB);

        List<Subtask> result = taskManager.getSubtasksForEpic(epicA.getId());

        assertEquals(List.of(subtaskA), result);
    }
}