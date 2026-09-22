package tasktracker;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class Epic extends Task {
    private final Map<Integer, Subtask> subtasks = new LinkedHashMap<>();

    public Epic(String title, String description) {
        super(title, description);
    }

    @Override
    public TaskType getType() {
        return TaskType.EPIC;
    }

    /**
     * Статус эпика всегда вычисляется по статусам подзадач, а не хранится независимо.
     */
    public void updateStatus() {
        this.status = EpicStatusCalculator.calculate(getSubtasks());
    }

    public List<Subtask> getSubtasks() {
        return new ArrayList<>(subtasks.values());
    }

    public void addSubtask(Subtask subtask) {
        subtasks.put(subtask.getId(), subtask);
        updateStatus();
    }

    public void removeSubtaskById(int id) {
        subtasks.remove(id);
        updateStatus();
    }

    @Override
    public String toString() {
        return "Epic{id=" + id + ", title='" + title + "', description='" + description + "', status=" + status + "}";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        if (!super.equals(o)) {
            return false;
        }
        Epic epic = (Epic) o;
        return Objects.equals(subtasks.keySet(), epic.subtasks.keySet());
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), subtasks.keySet());
    }
}