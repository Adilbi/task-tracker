package tasktracker.epic;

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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tasktracker.account.CurrentUserId;
import tasktracker.epic.EpicDtos.EpicRequest;
import tasktracker.epic.EpicDtos.EpicView;
import tasktracker.task.TaskDtos.TaskView;
import tasktracker.task.TaskService;

import java.util.List;

@RestController
@RequestMapping("/api/epics")
@RequiredArgsConstructor
public class EpicController {
    private final EpicService epics;
    private final TaskService tasks;

    @GetMapping
    public List<EpicView> list(@CurrentUserId long userId) {
        return epics.list(userId);
    }

    @GetMapping("/{id}")
    public EpicView get(@CurrentUserId long userId, @PathVariable long id) {
        return epics.get(userId, id);
    }

    @GetMapping("/{id}/tasks")
    public List<TaskView> tasks(@CurrentUserId long userId, @PathVariable long id) {
        epics.get(userId, id);
        return tasks.list(userId, null, null, id, null);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EpicView create(@CurrentUserId long userId, @Valid @RequestBody EpicRequest request) {
        return epics.create(userId, request);
    }

    @PutMapping("/{id}")
    public EpicView update(@CurrentUserId long userId, @PathVariable long id, @Valid @RequestBody EpicRequest request) {
        return epics.update(userId, id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@CurrentUserId long userId, @PathVariable long id) {
        epics.delete(userId, id);
    }
}
