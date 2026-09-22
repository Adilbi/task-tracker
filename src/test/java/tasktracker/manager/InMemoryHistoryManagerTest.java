package tasktracker.manager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tasktracker.Task;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryHistoryManagerTest {

    private InMemoryHistoryManager historyManager;

    @BeforeEach
    void setUp() {
        historyManager = new InMemoryHistoryManager();
    }

    private static Task taskWithId(int id) {
        Task task = new Task("title-" + id, "description-" + id);
        task.setId(id);
        return task;
    }

    @Test
    void newHistoryIsEmpty() {
        assertTrue(historyManager.getHistory().isEmpty());
    }

    @Test
    void reAddingTaskMovesItToTheEndInsteadOfDuplicating() {
        historyManager.add(taskWithId(1));
        historyManager.add(taskWithId(2));
        historyManager.add(taskWithId(3));
        historyManager.add(taskWithId(1));

        List<Task> history = historyManager.getHistory();
        assertEquals(List.of(2, 3, 1), history.stream().map(Task::getId).toList());
    }

    @Test
    void removeFromTheMiddleKeepsOrderOfNeighbours() {
        historyManager.add(taskWithId(1));
        historyManager.add(taskWithId(2));
        historyManager.add(taskWithId(3));

        historyManager.remove(2);

        assertEquals(List.of(1, 3), historyManager.getHistory().stream().map(Task::getId).toList());
    }

    @Test
    void removeHeadAndTailWorks() {
        historyManager.add(taskWithId(1));
        historyManager.add(taskWithId(2));
        historyManager.add(taskWithId(3));

        historyManager.remove(1);
        historyManager.remove(3);

        assertEquals(List.of(2), historyManager.getHistory().stream().map(Task::getId).toList());
    }

    @Test
    void removingUnknownIdIsANoOp() {
        historyManager.add(taskWithId(1));
        historyManager.remove(999);
        assertEquals(1, historyManager.getHistory().size());
    }

    @Test
    void clearEmptiesTheHistory() {
        historyManager.add(taskWithId(1));
        historyManager.add(taskWithId(2));
        historyManager.clear();
        assertTrue(historyManager.getHistory().isEmpty());
    }
}