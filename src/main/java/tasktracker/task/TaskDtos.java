package tasktracker.task;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;

public final class TaskDtos {
    private TaskDtos() {
    }

    public record TaskRequest(
            @NotBlank(message = "Введите название") @Size(max = 200, message = "Название не длиннее 200 символов") String title,
            @Size(max = 5000, message = "Описание не длиннее 5000 символов") String description,
            Status status,
            Priority priority,
            LocalDate dueDate,
            Long epicId) {
    }

    /** beforeId: задача, перед которой встать; null означает конец колонки. */
    public record MoveRequest(@NotNull(message = "Укажите статус") Status status, Long beforeId) {
    }

    public record TaskView(long id, Long epicId, String title, String description, Status status, Priority priority,
                           LocalDate dueDate, int position, Instant createdAt, Instant updatedAt) {
        static TaskView of(Task t) {
            return new TaskView(t.getId(), t.getEpicId(), t.getTitle(), t.getDescription(), t.getStatus(),
                    t.getPriority(), t.getDueDate(), t.getPosition(), t.getCreatedAt(), t.getUpdatedAt());
        }
    }
}
