package tasktracker.manager;

import tasktracker.Epic;
import tasktracker.Subtask;
import tasktracker.Task;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class InMemoryTaskManager implements TaskManager {
    private final Map<Integer, Task> tasks = new LinkedHashMap<>();
    private final Map<Integer, Epic> epics = new LinkedHashMap<>();
    private final Map<Integer, Subtask> subtasks = new LinkedHashMap<>();
    private final HistoryManager historyManager;
    private int uniqueId = 1;

    public InMemoryTaskManager() {
        this(new InMemoryHistoryManager());
    }

    public InMemoryTaskManager(HistoryManager historyManager) {
        this.historyManager = historyManager;
    }

    @Override
    public void createTask(Task task) {
        task.setId(nextId());
        tasks.put(task.getId(), task);
    }

    @Override
    public void createEpic(Epic epic) {
        epic.setId(nextId());
        epics.put(epic.getId(), epic);
    }

    @Override
    public void createSubtask(Subtask subtask) {
        subtask.setId(nextId());
        subtasks.put(subtask.getId(), subtask);
        subtask.getEpic().addSubtask(subtask);
    }

    @Override
    public void updateTask(Task task) {
        requireExists(tasks, task.getId(), "Задача");
        tasks.put(task.getId(), task);
    }

    @Override
    public void updateEpic(Epic epic) {
        Epic existing = epics.get(epic.getId());
        if (existing == null) {
            throw new TaskNotFoundException("Эпик с id " + epic.getId() + " не найден");
        }
        // Статус эпика не редактируется напрямую - он всегда пересчитывается по подзадачам.
        existing.setTitle(epic.getTitle());
        existing.setDescription(epic.getDescription());
    }

    @Override
    public void updateSubtask(Subtask subtask) {
        requireExists(subtasks, subtask.getId(), "Подзадача");
        subtasks.put(subtask.getId(), subtask);
        subtask.getEpic().addSubtask(subtask);
    }

    @Override
    public Task getTaskById(int id) {
        Task task = tasks.get(id);
        if (task != null) {
            historyManager.add(task);
        }
        return task;
    }

    @Override
    public Epic getEpicById(int id) {
        Epic epic = epics.get(id);
        if (epic != null) {
            historyManager.add(epic);
        }
        return epic;
    }

    @Override
    public Subtask getSubtaskById(int id) {
        Subtask subtask = subtasks.get(id);
        if (subtask != null) {
            historyManager.add(subtask);
        }
        return subtask;
    }

    @Override
    public boolean removeTaskById(int id) {
        boolean removed = tasks.remove(id) != null;
        if (removed) {
            historyManager.remove(id);
        }
        return removed;
    }

    @Override
    public boolean removeEpicById(int id) {
        Epic epic = epics.remove(id);
        if (epic == null) {
            return false;
        }
        for (Subtask subtask : epic.getSubtasks()) {
            subtasks.remove(subtask.getId());
            historyManager.remove(subtask.getId());
        }
        historyManager.remove(id);
        return true;
    }

    @Override
    public boolean removeSubtaskById(int id) {
        Subtask subtask = subtasks.remove(id);
        if (subtask == null) {
            return false;
        }
        subtask.getEpic().removeSubtaskById(id);
        historyManager.remove(id);
        return true;
    }

    @Override
    public List<Task> getAllTasks() {
        return new ArrayList<>(tasks.values());
    }

    @Override
    public List<Epic> getAllEpics() {
        return new ArrayList<>(epics.values());
    }

    @Override
    public List<Subtask> getAllSubtasks() {
        return new ArrayList<>(subtasks.values());
    }

    @Override
    public List<Subtask> getSubtasksForEpic(int epicId) {
        Epic epic = epics.get(epicId);
        return epic == null ? List.of() : epic.getSubtasks();
    }

    @Override
    public void clearAllStorage() {
        tasks.clear();
        epics.clear();
        subtasks.clear();
        historyManager.clear();
    }

    @Override
    public List<Task> getHistory() {
        return historyManager.getHistory();
    }

    protected HistoryManager getHistoryManager() {
        return historyManager;
    }

    /**
     * Восстанавливает задачу с уже присвоенным id (например, из файла), не выдавая новый.
     * В отличие от create*, не запускает побочных эффектов сохранения у наследников.
     */
    protected void restoreTask(Task task) {
        tasks.put(task.getId(), task);
        advanceUniqueId(task.getId());
    }

    protected void restoreEpic(Epic epic) {
        epics.put(epic.getId(), epic);
        advanceUniqueId(epic.getId());
    }

    protected void restoreSubtask(Subtask subtask) {
        subtasks.put(subtask.getId(), subtask);
        subtask.getEpic().addSubtask(subtask);
        advanceUniqueId(subtask.getId());
    }

    private void advanceUniqueId(int usedId) {
        if (usedId >= uniqueId) {
            uniqueId = usedId + 1;
        }
    }

    private int nextId() {
        return uniqueId++;
    }

    private static void requireExists(Map<Integer, ?> storage, int id, String entityName) {
        if (!storage.containsKey(id)) {
            throw new TaskNotFoundException(entityName + " с id " + id + " не найдена");
        }
    }
}