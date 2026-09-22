package tasktracker.manager;

import tasktracker.Epic;
import tasktracker.Subtask;
import tasktracker.Task;

import java.util.List;

/**
 * Контракт хранилища задач. Реализации: {@link InMemoryTaskManager} (в памяти),
 * {@link FileBackedTasksManager} (CSV-файл) и {@code tasktracker.manager.jdbc.JdbcTaskManager}
 * (PostgreSQL). Ни одного default-метода намеренно: реализация обязана предоставить
 * реальное поведение для каждого пункта контракта, а не молчаливую заглушку.
 */
public interface TaskManager {

    void createTask(Task task);

    void createEpic(Epic epic);

    void createSubtask(Subtask subtask);

    void updateTask(Task task);

    void updateEpic(Epic epic);

    void updateSubtask(Subtask subtask);

    Task getTaskById(int id);

    Epic getEpicById(int id);

    Subtask getSubtaskById(int id);

    boolean removeTaskById(int id);

    boolean removeEpicById(int id);

    boolean removeSubtaskById(int id);

    List<Task> getAllTasks();

    List<Epic> getAllEpics();

    List<Subtask> getAllSubtasks();

    List<Subtask> getSubtasksForEpic(int epicId);

    void clearAllStorage();

    List<Task> getHistory();
}