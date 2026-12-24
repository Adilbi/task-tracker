package tasktracker.task;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface TaskRepository extends JpaRepository<Task, Long>, JpaSpecificationExecutor<Task> {
    Optional<Task> findByIdAndOwnerId(Long id, Long ownerId);

    List<Task> findByOwnerIdAndStatusOrderByPositionAscIdAsc(Long ownerId, Status status);

    @Query("select coalesce(max(t.position), -1) + 1 from Task t where t.ownerId = :ownerId and t.status = :status")
    int nextPosition(Long ownerId, Status status);

    record StatusCount(Long epicId, Status status, long count) {
    }

    @Query("""
            select new tasktracker.task.TaskRepository$StatusCount(t.epicId, t.status, count(t))
            from Task t where t.ownerId = :ownerId and t.epicId is not null
            group by t.epicId, t.status""")
    List<StatusCount> countByEpic(Long ownerId);
}
