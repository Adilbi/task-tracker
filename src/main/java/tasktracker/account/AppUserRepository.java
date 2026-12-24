package tasktracker.account;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {
    Optional<AppUser> findByEmail(String email);

    boolean existsByEmail(String email);

    /** Блокирует строку пользователя, чтобы параллельные перестановки задач шли по очереди. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from AppUser u where u.id = :id")
    Optional<AppUser> lockById(Long id);

    /** После любой смены пароля отправленная ранее ссылка сброса больше не нужна. */
    @Modifying
    @Query(value = "DELETE FROM password_resets WHERE user_id = :id", nativeQuery = true)
    void cancelPasswordReset(Long id);
}
