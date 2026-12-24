package tasktracker.epic;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tasktracker.common.ApiException;
import tasktracker.epic.EpicDtos.EpicRequest;
import tasktracker.epic.EpicDtos.EpicView;
import tasktracker.task.TaskRepository;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional
public class EpicService {
    private final EpicRepository epics;
    private final TaskRepository tasks;

    @Transactional(readOnly = true)
    public List<EpicView> list(long ownerId) {
        Map<Long, EpicProgress> progress = progress(ownerId);
        return epics.findByOwnerIdOrderByIdDesc(ownerId).stream()
                .map(epic -> EpicView.of(epic, progress.getOrDefault(epic.getId(), EpicProgress.EMPTY)))
                .toList();
    }

    @Transactional(readOnly = true)
    public EpicView get(long ownerId, long id) {
        return view(find(ownerId, id));
    }

    public EpicView create(long ownerId, EpicRequest request) {
        Epic epic = new Epic();
        epic.setOwnerId(ownerId);
        apply(epic, request);
        return EpicView.of(epics.save(epic), EpicProgress.EMPTY);
    }

    public EpicView update(long ownerId, long id, EpicRequest request) {
        Epic epic = find(ownerId, id);
        apply(epic, request);
        epic.setUpdatedAt(Instant.now());
        return view(epic);
    }

    /** Задачи эпика удаляет сама база (ON DELETE CASCADE). */
    public void delete(long ownerId, long id) {
        epics.delete(find(ownerId, id));
    }

    private EpicView view(Epic epic) {
        return EpicView.of(epic, progress(epic.getOwnerId()).getOrDefault(epic.getId(), EpicProgress.EMPTY));
    }

    private Map<Long, EpicProgress> progress(long ownerId) {
        Map<Long, EpicProgress> result = new HashMap<>();
        for (TaskRepository.StatusCount row : tasks.countByEpic(ownerId)) {
            result.put(row.epicId(), result.getOrDefault(row.epicId(), EpicProgress.EMPTY).plus(row.status(), row.count()));
        }
        return result;
    }

    private void apply(Epic epic, EpicRequest request) {
        epic.setTitle(request.title().strip());
        epic.setDescription(request.description() == null ? "" : request.description().strip());
        epic.setColor(request.color() == null ? EpicColor.CLAY : request.color());
    }

    private Epic find(long ownerId, long id) {
        return epics.findByIdAndOwnerId(id, ownerId).orElseThrow(() -> ApiException.notFound("Эпик не найден"));
    }
}
