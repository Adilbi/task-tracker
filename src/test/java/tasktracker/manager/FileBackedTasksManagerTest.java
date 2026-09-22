package tasktracker.manager;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tasktracker.Epic;
import tasktracker.Status;
import tasktracker.Subtask;
import tasktracker.Task;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FileBackedTasksManagerTest {

    @TempDir
    Path tempDir;

    private Path dataFile() {
        return tempDir.resolve("tasks.csv");
    }

    @Test
    void loadingSavedSubtaskDoesNotThrow() {
        // Регрессия на баг: раньше fromString создавал Subtask с epic=null,
        // и createSubtask бросал IllegalArgumentException при загрузке файла.
        FileBackedTasksManager manager = new FileBackedTasksManager(dataFile());
        Epic epic = new Epic("epic", "desc");
        manager.createEpic(epic);
        manager.createSubtask(new Subtask("sub", "desc", epic));

        assertDoesNotThrow(() -> FileBackedTasksManager.loadFromFile(dataFile()));
    }

    @Test
    void reloadedManagerPreservesOriginalIds() {
        // Регрессия на баг: раньше createTask() при загрузке выдавал новый id,
        // затирая тот, что был сохранён в файле.
        FileBackedTasksManager manager = new FileBackedTasksManager(dataFile());
        Task task = new Task("task", "desc");
        manager.createTask(task);
        int originalId = task.getId();

        FileBackedTasksManager reloaded = FileBackedTasksManager.loadFromFile(dataFile());

        assertEquals(originalId, reloaded.getAllTasks().get(0).getId());
    }

    @Test
    void reloadedManagerContinuesIdSequenceAfterMaxLoadedId() {
        FileBackedTasksManager manager = new FileBackedTasksManager(dataFile());
        manager.createTask(new Task("task-1", "desc"));
        manager.createTask(new Task("task-2", "desc"));

        FileBackedTasksManager reloaded = FileBackedTasksManager.loadFromFile(dataFile());
        Task next = new Task("task-3", "desc");
        reloaded.createTask(next);

        assertEquals(3, next.getId());
    }

    @Test
    void titleAndDescriptionWithCommasAndQuotesSurviveARoundTrip() {
        // Регрессия на баг: наивный split(",") ломал CSV, если в тексте была запятая.
        FileBackedTasksManager manager = new FileBackedTasksManager(dataFile());
        String tricky = "Купить хлеб, молоко и \"особый\" сыр";
        manager.createTask(new Task(tricky, "описание, тоже с запятой"));

        FileBackedTasksManager reloaded = FileBackedTasksManager.loadFromFile(dataFile());

        assertEquals(tricky, reloaded.getAllTasks().get(0).getTitle());
        assertEquals("описание, тоже с запятой", reloaded.getAllTasks().get(0).getDescription());
    }

    @Test
    void reloadedSubtaskIsLinkedToTheCorrectEpic() {
        FileBackedTasksManager manager = new FileBackedTasksManager(dataFile());
        Epic epic = new Epic("epic", "desc");
        manager.createEpic(epic);
        Subtask subtask = new Subtask("sub", "desc", epic);
        manager.createSubtask(subtask);
        subtask.setStatus(Status.DONE);
        manager.updateSubtask(subtask);

        FileBackedTasksManager reloaded = FileBackedTasksManager.loadFromFile(dataFile());

        Epic reloadedEpic = reloaded.getAllEpics().get(0);
        assertEquals(1, reloadedEpic.getSubtasks().size());
        assertEquals(Status.DONE, reloadedEpic.getStatus());
        assertEquals(reloadedEpic.getId(), reloaded.getAllSubtasks().get(0).getEpicId());
    }

    @Test
    void reloadedManagerRestoresViewHistoryOrder() {
        FileBackedTasksManager manager = new FileBackedTasksManager(dataFile());
        Task first = new Task("first", "desc");
        Task second = new Task("second", "desc");
        manager.createTask(first);
        manager.createTask(second);
        manager.getTaskById(second.getId());
        manager.getTaskById(first.getId());

        FileBackedTasksManager reloaded = FileBackedTasksManager.loadFromFile(dataFile());

        List<Integer> historyIds = reloaded.getHistory().stream().map(Task::getId).toList();
        assertEquals(List.of(second.getId(), first.getId()), historyIds);
    }

    @Test
    void loadingFromMissingEpicReferenceFailsLoudly() throws Exception {
        java.nio.file.Files.writeString(dataFile(),
                "id,type,name,status,description,epic\n"
                        + "1,SUBTASK,\"orphan\",NEW,\"desc\",999\n\n");

        assertThrows(ManagerSaveException.class, () -> FileBackedTasksManager.loadFromFile(dataFile()));
    }
}