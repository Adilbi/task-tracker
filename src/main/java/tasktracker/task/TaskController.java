package tasktracker.task;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tasktracker.account.CurrentUserId;
import tasktracker.task.TaskDtos.MoveRequest;
import tasktracker.task.TaskDtos.TaskRequest;
import tasktracker.task.TaskDtos.TaskView;

import java.util.List;

@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
public class TaskController {
    private final TaskService tasks;

    @GetMapping
    public List<TaskView> list(@CurrentUserId long userId,
                               @RequestParam(required = false) Status status,
                               @RequestParam(required = false) Priority priority,
                               @RequestParam(required = false) Long epicId,
                               @RequestParam(required = false) String q) {
        return tasks.list(userId, status, priority, epicId, q);
    }

    @GetMapping("/{id}")
    public TaskView get(@CurrentUserId long userId, @PathVariable long id) {
        return tasks.get(userId, id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TaskView create(@CurrentUserId long userId, @Valid @RequestBody TaskRequest request) {
        return tasks.create(userId, request);
    }

    @PutMapping("/{id}")
    public TaskView update(@CurrentUserId long userId, @PathVariable long id, @Valid @RequestBody TaskRequest request) {
        return tasks.update(userId, id, request);
    }

    @PostMapping("/{id}/move")
    public TaskView move(@CurrentUserId long userId, @PathVariable long id, @Valid @RequestBody MoveRequest request) {
        return tasks.move(userId, id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@CurrentUserId long userId, @PathVariable long id) {
        tasks.delete(userId, id);
    }
}
