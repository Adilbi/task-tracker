package tasktracker.epic;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EpicRepository extends JpaRepository<Epic, Long> {
    Optional<Epic> findByIdAndOwnerId(Long id, Long ownerId);

    boolean existsByIdAndOwnerId(Long id, Long ownerId);

    List<Epic> findByOwnerIdOrderByIdDesc(Long ownerId);
}
