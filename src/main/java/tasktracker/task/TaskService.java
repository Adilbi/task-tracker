package tasktracker.task;

import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tasktracker.account.AppUserRepository;
import tasktracker.common.ApiException;
import tasktracker.epic.EpicRepository;
import tasktracker.task.TaskDtos.MoveRequest;
import tasktracker.task.TaskDtos.TaskRequest;
import tasktracker.task.TaskDtos.TaskView;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional
public class TaskService {
    private final TaskRepository tasks;
    private final EpicRepository epics;
    private final AppUserRepository users;

    @Transactional(readOnly = true)
    public List<TaskView> list(long ownerId, Status status, Priority priority, Long epicId, String query) {
        return tasks.findAll((root, cq, cb) -> {
            List<Predicate> where = new ArrayList<>();
            where.add(cb.equal(root.get("ownerId"), ownerId));
            if (status != null) {
                where.add(cb.equal(root.get("status"), status));
            }
            if (priority != null) {
                where.add(cb.equal(root.get("priority"), priority));
            }
            if (epicId != null) {
                where.add(cb.equal(root.get("epicId"), epicId));
            }
            if (query != null && !query.isBlank()) {
                String escaped = query.strip().toLowerCase(Locale.ROOT)
                        .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
                where.add(cb.like(cb.lower(root.get("title")), "%" + escaped + "%", '\\'));
            }
            return cb.and(where.toArray(Predicate[]::new));
        }, Sort.by("position", "id")).stream().map(TaskView::of).toList();
    }

    @Transactional(readOnly = true)
    public TaskView get(long ownerId, long id) {
        return TaskView.of(find(ownerId, id));
    }

    public TaskView create(long ownerId, TaskRequest request) {
        lockBoard(ownerId);
        Task task = new Task();
        task.setOwnerId(ownerId);
        task.setStatus(request.status() == null ? Status.NEW : request.status());
        task.setPosition(tasks.nextPosition(ownerId, task.getStatus()));
        apply(task, request);
        return TaskView.of(tasks.save(task));
    }

    public TaskView update(long ownerId, long id, TaskRequest request) {
        lockBoard(ownerId);
        Task task = find(ownerId, id);
        if (request.status() != null && request.status() != task.getStatus()) {
            task.setPosition(tasks.nextPosition(ownerId, request.status()));
            task.setStatus(request.status());
        }
        apply(task, request);
        task.setUpdatedAt(Instant.now());
        return TaskView.of(task);
    }

    /** Ставит задачу в нужное место колонки и заново нумерует колонку. */
    public TaskView move(long ownerId, long id, MoveRequest request) {
        lockBoard(ownerId);
        Task task = find(ownerId, id);
        List<Task> column = new ArrayList<>(tasks.findByOwnerIdAndStatusOrderByPositionAscIdAsc(ownerId, request.status()));
        column.removeIf(t -> t.getId().equals(id));
        int index = column.size();
        for (int i = 0; i < column.size(); i++) {
            if (column.get(i).getId().equals(request.beforeId())) {
                index = i;
                break;
            }
        }
        column.add(index, task);
        if (task.getStatus() != request.status()) {
            task.setStatus(request.status());
            task.setUpdatedAt(Instant.now());
        }
        for (int i = 0; i < column.size(); i++) {
            column.get(i).setPosition(i);
        }
        return TaskView.of(task);
    }

    public void delete(long ownerId, long id) {
        tasks.delete(find(ownerId, id));
    }

    private void apply(Task task, TaskRequest request) {
        if (request.epicId() != null && !epics.existsByIdAndOwnerId(request.epicId(), task.getOwnerId())) {
            throw ApiException.badRequest("Такого эпика нет");
        }
        task.setTitle(request.title().strip());
        task.setDescription(request.description() == null ? "" : request.description().strip());
        task.setPriority(request.priority() == null ? Priority.MEDIUM : request.priority());
        task.setDueDate(request.dueDate());
        task.setEpicId(request.epicId());
    }

    private Task find(long ownerId, long id) {
        return tasks.findByIdAndOwnerId(id, ownerId).orElseThrow(() -> ApiException.notFound("Задача не найдена"));
    }

    private void lockBoard(long ownerId) {
        users.lockById(ownerId);
    }
}
