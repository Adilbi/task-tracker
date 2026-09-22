package tasktracker.manager;

import tasktracker.Epic;
import tasktracker.Status;
import tasktracker.Subtask;
import tasktracker.Task;
import tasktracker.TaskType;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Хранит состояние в памяти (наследует InMemoryTaskManager) и синхронизирует
 * каждое изменение с CSV-файлом. Формат: заголовок, строки задач/эпиков/подзадач
 * (поля title/description экранированы в кавычки, как в обычном CSV), пустая строка
 * разделитель, затем строка с id-шниками истории просмотров через запятую.
 */
public class FileBackedTasksManager extends InMemoryTaskManager {
    private static final String CSV_HEADER = "id,type,name,status,description,epic";

    private final Path filePath;

    public FileBackedTasksManager(Path filePath) {
        this(filePath, new InMemoryHistoryManager());
    }

    public FileBackedTasksManager(Path filePath, HistoryManager historyManager) {
        super(historyManager);
        this.filePath = filePath;
    }

    @Override
    public void createTask(Task task) {
        super.createTask(task);
        save();
    }

    @Override
    public void createEpic(Epic epic) {
        super.createEpic(epic);
        save();
    }

    @Override
    public void createSubtask(Subtask subtask) {
        super.createSubtask(subtask);
        save();
    }

    @Override
    public void updateTask(Task task) {
        super.updateTask(task);
        save();
    }

    @Override
    public void updateEpic(Epic epic) {
        super.updateEpic(epic);
        save();
    }

    @Override
    public void updateSubtask(Subtask subtask) {
        super.updateSubtask(subtask);
        save();
    }

    @Override
    public Task getTaskById(int id) {
        Task task = super.getTaskById(id);
        save();
        return task;
    }

    @Override
    public Epic getEpicById(int id) {
        Epic epic = super.getEpicById(id);
        save();
        return epic;
    }

    @Override
    public Subtask getSubtaskById(int id) {
        Subtask subtask = super.getSubtaskById(id);
        save();
        return subtask;
    }

    @Override
    public boolean removeTaskById(int id) {
        boolean removed = super.removeTaskById(id);
        save();
        return removed;
    }

    @Override
    public boolean removeEpicById(int id) {
        boolean removed = super.removeEpicById(id);
        save();
        return removed;
    }

    @Override
    public boolean removeSubtaskById(int id) {
        boolean removed = super.removeSubtaskById(id);
        save();
        return removed;
    }

    @Override
    public void clearAllStorage() {
        super.clearAllStorage();
        save();
    }

    public void save() {
        try {
            StringBuilder sb = new StringBuilder();
            sb.append(CSV_HEADER).append('\n');
            for (Task task : getAllTasks()) {
                sb.append(toCsvLine(task)).append('\n');
            }
            for (Epic epic : getAllEpics()) {
                sb.append(toCsvLine(epic)).append('\n');
            }
            for (Subtask subtask : getAllSubtasks()) {
                sb.append(toCsvLine(subtask)).append('\n');
            }
            sb.append('\n');
            sb.append(historyToString(getHistory()));

            Files.writeString(filePath, sb.toString());
        } catch (IOException e) {
            throw new ManagerSaveException("Не удалось сохранить данные в файл: " + filePath, e);
        }
    }

    private static String toCsvLine(Task task) {
        String epicId = task instanceof Subtask sub ? String.valueOf(sub.getEpicId()) : "";
        return String.join(",",
                String.valueOf(task.getId()),
                task.getType().name(),
                escapeCsv(task.getTitle()),
                task.getStatus().name(),
                escapeCsv(task.getDescription()),
                epicId);
    }

    private static String escapeCsv(String value) {
        String safe = value == null ? "" : value;
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }

    private static List<String> parseCsvLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(c);
                }
            } else if (c == '"') {
                inQuotes = true;
            } else if (c == ',') {
                fields.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        fields.add(current.toString());
        return fields;
    }

    private static String historyToString(List<Task> history) {
        StringBuilder sb = new StringBuilder();
        for (Task task : history) {
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(task.getId());
        }
        return sb.toString();
    }

    private static List<Integer> historyFromString(String value) {
        List<Integer> ids = new ArrayList<>();
        if (value == null || value.isBlank()) {
            return ids;
        }
        for (String part : value.split(",")) {
            ids.add(Integer.parseInt(part.trim()));
        }
        return ids;
    }

    public static FileBackedTasksManager loadFromFile(Path path) {
        try {
            String content = Files.readString(path);
            FileBackedTasksManager manager = new FileBackedTasksManager(path);
            if (content.isBlank()) {
                return manager;
            }

            String[] lines = content.split("\n", -1);

            int separatorIndex = lines.length;
            for (int i = 0; i < lines.length; i++) {
                if (lines[i].isEmpty()) {
                    separatorIndex = i;
                    break;
                }
            }

            Map<Integer, Task> restoredById = new HashMap<>();
            List<List<String>> deferredSubtaskRows = new ArrayList<>();

            // Первый проход: обычные задачи и эпики. Подзадачи откладываем,
            // т.к. их Epic должен существовать в памяти ДО создания Subtask.
            for (int i = 1; i < separatorIndex; i++) {
                if (lines[i].isEmpty()) {
                    continue;
                }
                List<String> fields = parseCsvLine(lines[i]);
                TaskType type = TaskType.valueOf(fields.get(1));

                if (type == TaskType.SUBTASK) {
                    deferredSubtaskRows.add(fields);
                    continue;
                }

                int id = Integer.parseInt(fields.get(0));
                String name = fields.get(2);
                Status status = Status.valueOf(fields.get(3));
                String description = fields.get(4);

                if (type == TaskType.EPIC) {
                    Epic epic = new Epic(name, description);
                    epic.setId(id);
                    manager.restoreEpic(epic);
                    restoredById.put(id, epic);
                } else {
                    Task task = new Task(name, description);
                    task.setId(id);
                    task.setStatus(status);
                    manager.restoreTask(task);
                    restoredById.put(id, task);
                }
            }

            // Второй проход: подзадачи - их родительский Epic уже гарантированно восстановлен.
            for (List<String> fields : deferredSubtaskRows) {
                int id = Integer.parseInt(fields.get(0));
                String name = fields.get(2);
                Status status = Status.valueOf(fields.get(3));
                String description = fields.get(4);
                int epicId = Integer.parseInt(fields.get(5));

                Task epicTask = restoredById.get(epicId);
                if (!(epicTask instanceof Epic epic)) {
                    throw new ManagerSaveException(
                            "Подзадача id=" + id + " ссылается на несуществующий эпик id=" + epicId, null);
                }

                Subtask subtask = new Subtask(name, description, epic);
                subtask.setId(id);
                subtask.setStatus(status);
                manager.restoreSubtask(subtask);
                restoredById.put(id, subtask);
            }

            for (Epic epic : manager.getAllEpics()) {
                epic.updateStatus();
            }

            if (separatorIndex + 1 < lines.length) {
                List<Integer> historyIds = historyFromString(lines[separatorIndex + 1]);
                for (Integer id : historyIds) {
                    Task task = restoredById.get(id);
                    if (task != null) {
                        manager.getHistoryManager().add(task);
                    }
                }
            }

            return manager;
        } catch (IOException e) {
            throw new ManagerSaveException("Ошибка чтения файла: " + path, e);
        }
    }
}