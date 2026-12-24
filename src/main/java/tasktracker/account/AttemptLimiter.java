package tasktracker.account;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import tasktracker.common.ApiException;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Ограничивает число попыток за окно времени. Счётчики живут в памяти одного сервера. */
@Component
public class AttemptLimiter {
    private static final Duration WINDOW = Duration.ofMinutes(15);
    private static final int CLEANUP_SIZE = 10_000;

    private record Attempts(Instant since, int count) {
        boolean expired() {
            return since.plus(WINDOW).isBefore(Instant.now());
        }
    }

    private final Map<String, Attempts> attempts = new ConcurrentHashMap<>();

    /** Засчитывает попытку и отклоняет её, если лимит превышен. */
    public void hit(String key, int limit) {
        if (attempts.size() > CLEANUP_SIZE) {
            attempts.values().removeIf(Attempts::expired);
        }
        Attempts current = attempts.compute(key, (k, old) ->
                old == null || old.expired() ? new Attempts(Instant.now(), 1) : new Attempts(old.since(), old.count() + 1));
        if (current.count() > limit) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Слишком много попыток. Подождите 15 минут");
        }
    }

    public void reset(String key) {
        attempts.remove(key);
    }
}
