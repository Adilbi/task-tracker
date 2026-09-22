package tasktracker;

import java.util.List;

/**
 * Единое место, где живёт правило пересчёта статуса эпика по статусам его подзадач.
 * Используется и InMemoryTaskManager (через Epic.updateStatus), и JdbcTaskManager,
 * чтобы правило не было продублировано в двух реализациях хранилища.
 */
public final class EpicStatusCalculator {

    private EpicStatusCalculator() {
    }

    public static Status calculate(List<Subtask> subtasks) {
        if (subtasks.isEmpty()) {
            return Status.NEW;
        }

        boolean allNew = true;
        boolean allDone = true;
        for (Subtask subtask : subtasks) {
            if (subtask.getStatus() != Status.NEW) {
                allNew = false;
            }
            if (subtask.getStatus() != Status.DONE) {
                allDone = false;
            }
        }

        if (allDone) {
            return Status.DONE;
        }
        if (allNew) {
            return Status.NEW;
        }
        return Status.IN_PROGRESS;
    }
}