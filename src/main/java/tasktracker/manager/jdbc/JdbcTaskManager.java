package tasktracker.manager.jdbc;

import tasktracker.Epic;
import tasktracker.EpicStatusCalculator;
import tasktracker.Status;
import tasktracker.Subtask;
import tasktracker.Task;
import tasktracker.TaskType;
import tasktracker.manager.HistoryManager;
import tasktracker.manager.TaskManager;
import tasktracker.manager.TaskNotFoundException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * TaskManager поверх PostgreSQL. Все Task/Epic/Subtask лежат в одной таблице
 * `tasks` с дискриминатором `kind` (single table inheritance) - это то же
 * представление, что использовалось в CSV-формате FileBackedTasksManager,
 * только теперь источник истины - база, а не файл. DDL см. resources/schema.sql.
 *
 * История просмотров у этой реализации хранится в памяти (как и раньше),
 * персистентность истории в БД - осознанно не сделана в этой итерации
 * (см. README, раздел "Возможные развития").
 */
public class JdbcTaskManager implements TaskManager {

    private static final String SELECT_COLUMNS = "id, kind, title, description, status, epic_id";

    private final ConnectionManager connectionManager;
    private final HistoryManager historyManager;

    public JdbcTaskManager(ConnectionManager connectionManager, HistoryManager historyManager) {
        this.connectionManager = connectionManager;
        this.historyManager = historyManager;
    }

    @Override
    public void createTask(Task task) {
        insert(task, null);
    }

    @Override
    public void createEpic(Epic epic) {
        insert(epic, null);
    }

    @Override
    public void createSubtask(Subtask subtask) {
        insert(subtask, subtask.getEpicId());
        recalculateEpicStatus(subtask.getEpicId());
    }

    private void insert(Task task, Integer epicId) {
        String sql = "INSERT INTO tasks (kind, title, description, status, epic_id) VALUES (?, ?, ?, ?, ?)";
        try (Connection connection = connectionManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, task.getType().name());
            statement.setString(2, task.getTitle());
            statement.setString(3, task.getDescription());
            statement.setString(4, task.getStatus().name());
            if (epicId == null) {
                statement.setNull(5, Types.INTEGER);
            } else {
                statement.setInt(5, epicId);
            }
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    task.setId(keys.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Не удалось создать запись: " + task, e);
        }
    }

    @Override
    public void updateTask(Task task) {
        updateRow(task.getId(), task.getTitle(), task.getDescription(), task.getStatus(), TaskType.TASK);
    }

    @Override
    public void updateEpic(Epic epic) {
        // Статус эпика не редактируется напрямую - он всегда пересчитывается по подзадачам.
        String sql = "UPDATE tasks SET title = ?, description = ? WHERE id = ? AND kind = 'EPIC'";
        try (Connection connection = connectionManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, epic.getTitle());
            statement.setString(2, epic.getDescription());
            statement.setInt(3, epic.getId());
            if (statement.executeUpdate() == 0) {
                throw new TaskNotFoundException("Эпик с id " + epic.getId() + " не найден");
            }
        } catch (SQLException e) {
            throw new DataAccessException("Не удалось обновить эпик: " + epic, e);
        }
    }

    @Override
    public void updateSubtask(Subtask subtask) {
        updateRow(subtask.getId(), subtask.getTitle(), subtask.getDescription(), subtask.getStatus(), TaskType.SUBTASK);
        recalculateEpicStatus(subtask.getEpicId());
    }

    private void updateRow(int id, String title, String description, Status status, TaskType type) {
        String sql = "UPDATE tasks SET title = ?, description = ?, status = ? WHERE id = ? AND kind = ?";
        try (Connection connection = connectionManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, title);
            statement.setString(2, description);
            statement.setString(3, status.name());
            statement.setInt(4, id);
            statement.setString(5, type.name());
            if (statement.executeUpdate() == 0) {
                throw new TaskNotFoundException(type + " с id " + id + " не найдена");
            }
        } catch (SQLException e) {
            throw new DataAccessException("Не удалось обновить запись id=" + id, e);
        }
    }

    @Override
    public Task getTaskById(int id) {
        Task task = findOne(id, TaskType.TASK);
        if (task != null) {
            historyManager.add(task);
        }
        return task;
    }

    @Override
    public Epic getEpicById(int id) {
        Epic epic = (Epic) findOne(id, TaskType.EPIC);
        if (epic != null) {
            historyManager.add(epic);
        }
        return epic;
    }

    @Override
    public Subtask getSubtaskById(int id) {
        Subtask subtask = (Subtask) findOne(id, TaskType.SUBTASK);
        if (subtask != null) {
            historyManager.add(subtask);
        }
        return subtask;
    }

    private Task findOne(int id, TaskType type) {
        String sql = "SELECT " + SELECT_COLUMNS + " FROM tasks WHERE id = ? AND kind = ?";
        try (Connection connection = connectionManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            statement.setString(2, type.name());
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Не удалось прочитать запись id=" + id, e);
        }
    }

    @Override
    public boolean removeTaskById(int id) {
        boolean removed = deleteById(id, TaskType.TASK);
        if (removed) {
            historyManager.remove(id);
        }
        return removed;
    }

    @Override
    public boolean removeEpicById(int id) {
        List<Subtask> childSubtasks = getSubtasksForEpic(id);
        // ON DELETE CASCADE в schema.sql сам удалит строки подзадач в БД.
        boolean removed = deleteById(id, TaskType.EPIC);
        if (removed) {
            historyManager.remove(id);
            for (Subtask subtask : childSubtasks) {
                historyManager.remove(subtask.getId());
            }
        }
        return removed;
    }

    @Override
    public boolean removeSubtaskById(int id) {
        Task existing = findOne(id, TaskType.SUBTASK);
        if (existing == null) {
            return false;
        }
        int epicId = ((Subtask) existing).getEpicId();
        boolean removed = deleteById(id, TaskType.SUBTASK);
        if (removed) {
            historyManager.remove(id);
            recalculateEpicStatus(epicId);
        }
        return removed;
    }

    private boolean deleteById(int id, TaskType type) {
        String sql = "DELETE FROM tasks WHERE id = ? AND kind = ?";
        try (Connection connection = connectionManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            statement.setString(2, type.name());
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Не удалось удалить запись id=" + id, e);
        }
    }

    @Override
    public List<Task> getAllTasks() {
        List<Task> result = new ArrayList<>();
        String sql = "SELECT " + SELECT_COLUMNS + " FROM tasks WHERE kind = 'TASK' ORDER BY id";
        try (Connection connection = connectionManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                result.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Не удалось прочитать список задач", e);
        }
        return result;
    }

    @Override
    public List<Epic> getAllEpics() {
        List<Epic> result = new ArrayList<>();
        String sql = "SELECT " + SELECT_COLUMNS + " FROM tasks WHERE kind = 'EPIC' ORDER BY id";
        try (Connection connection = connectionManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                result.add((Epic) mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Не удалось прочитать список эпиков", e);
        }
        return result;
    }

    @Override
    public List<Subtask> getAllSubtasks() {
        List<Subtask> result = new ArrayList<>();
        String sql = "SELECT " + SELECT_COLUMNS + " FROM tasks WHERE kind = 'SUBTASK' ORDER BY id";
        try (Connection connection = connectionManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                result.add((Subtask) mapRow(rs));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Не удалось прочитать список подзадач", e);
        }
        return result;
    }

    @Override
    public List<Subtask> getSubtasksForEpic(int epicId) {
        Optional<Epic> epic = findBareEpicById(epicId);
        return epic.isEmpty() ? List.of() : findSubtasksOf(epicId, epic.get());
    }

    @Override
    public void clearAllStorage() {
        String sql = "DELETE FROM tasks";
        try (Connection connection = connectionManager.getConnection();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate(sql);
        } catch (SQLException e) {
            throw new DataAccessException("Не удалось очистить таблицу задач", e);
        }
        historyManager.clear();
    }

    @Override
    public List<Task> getHistory() {
        return historyManager.getHistory();
    }

    private Task mapRow(ResultSet rs) throws SQLException {
        TaskType type = TaskType.valueOf(rs.getString("kind"));
        int id = rs.getInt("id");
        String title = rs.getString("title");
        String description = rs.getString("description");
        Status status = Status.valueOf(rs.getString("status"));

        return switch (type) {
            case EPIC -> {
                Epic epic = new Epic(title, description);
                epic.setId(id);
                for (Subtask subtask : findSubtasksOf(id, epic)) {
                    epic.addSubtask(subtask);
                }
                yield epic;
            }
            case SUBTASK -> {
                int epicId = rs.getInt("epic_id");
                Epic epic = findBareEpicById(epicId)
                        .orElseThrow(() -> new DataAccessException(
                                "Подзадача id=" + id + " ссылается на несуществующий эпик id=" + epicId, null));
                Subtask subtask = new Subtask(title, description, epic);
                subtask.setId(id);
                subtask.setStatus(status);
                yield subtask;
            }
            case TASK -> {
                Task task = new Task(title, description);
                task.setId(id);
                task.setStatus(status);
                yield task;
            }
        };
    }

    private Optional<Epic> findBareEpicById(int id) {
        String sql = "SELECT id, title, description FROM tasks WHERE id = ? AND kind = 'EPIC'";
        try (Connection connection = connectionManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Epic epic = new Epic(rs.getString("title"), rs.getString("description"));
                epic.setId(rs.getInt("id"));
                return Optional.of(epic);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Не удалось прочитать эпик id=" + id, e);
        }
    }

    private List<Subtask> findSubtasksOf(int epicId, Epic parentEpic) {
        String sql = "SELECT id, title, description, status FROM tasks WHERE kind = 'SUBTASK' AND epic_id = ? ORDER BY id";
        List<Subtask> result = new ArrayList<>();
        try (Connection connection = connectionManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, epicId);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    Subtask subtask = new Subtask(rs.getString("title"), rs.getString("description"), parentEpic);
                    subtask.setId(rs.getInt("id"));
                    subtask.setStatus(Status.valueOf(rs.getString("status")));
                    result.add(subtask);
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Не удалось прочитать подзадачи эпика id=" + epicId, e);
        }
        return result;
    }

    private void recalculateEpicStatus(int epicId) {
        Epic bareEpic = findBareEpicById(epicId)
                .orElseThrow(() -> new TaskNotFoundException("Эпик с id " + epicId + " не найден"));
        Status status = EpicStatusCalculator.calculate(findSubtasksOf(epicId, bareEpic));

        String sql = "UPDATE tasks SET status = ? WHERE id = ? AND kind = 'EPIC'";
        try (Connection connection = connectionManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status.name());
            statement.setInt(2, epicId);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Не удалось пересчитать статус эпика id=" + epicId, e);
        }
    }
}