package tasktracker.history;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tasktracker.account.CurrentUserId;
import tasktracker.history.HistoryService.HistoryItem;
import tasktracker.history.HistoryService.Kind;

import java.util.List;

@RestController
@RequestMapping("/api/history")
@RequiredArgsConstructor
public class HistoryController {
    private final HistoryService history;

    public record ViewRequest(@NotNull(message = "Укажите тип") Kind kind, @NotNull(message = "Укажите id") Long id) {
    }

    @GetMapping
    public List<HistoryItem> list(@CurrentUserId long userId) {
        return history.list(userId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void record(@CurrentUserId long userId, @Valid @RequestBody ViewRequest request) {
        history.record(userId, request.kind(), request.id());
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clear(@CurrentUserId long userId) {
        history.clear(userId);
    }
}
