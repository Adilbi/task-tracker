package tasktracker.epic;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import tasktracker.task.Status;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EpicProgressTest {

    @ParameterizedTest
    @CsvSource({"0,0,0,NEW", "2,0,0,NEW", "0,0,3,DONE", "1,0,1,IN_PROGRESS", "0,1,0,IN_PROGRESS", "1,1,1,IN_PROGRESS"})
    void statusFollowsTasks(long fresh, long inProgress, long done, Status expected) {
        assertEquals(expected, new EpicProgress(fresh, inProgress, done).status());
    }
}
