package tasktracker.epic;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import tasktracker.task.Status;

import java.time.Instant;

public final class EpicDtos {
    private EpicDtos() {
    }

    public record EpicRequest(
            @NotBlank(message = "Введите название") @Size(max = 200, message = "Название не длиннее 200 символов") String title,
            @Size(max = 5000, message = "Описание не длиннее 5000 символов") String description,
            EpicColor color) {
    }

    public record EpicView(long id, String title, String description, EpicColor color, Status status,
                           long total, long done, Instant createdAt, Instant updatedAt) {
        static EpicView of(Epic e, EpicProgress progress) {
            return new EpicView(e.getId(), e.getTitle(), e.getDescription(), e.getColor(), progress.status(),
                    progress.total(), progress.done(), e.getCreatedAt(), e.getUpdatedAt());
        }
    }
}
