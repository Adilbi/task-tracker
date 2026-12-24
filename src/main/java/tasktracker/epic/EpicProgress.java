package tasktracker.epic;

import tasktracker.task.Status;

/** Статус эпика нигде не хранится: он всегда вычисляется по его задачам. */
public record EpicProgress(long fresh, long inProgress, long done) {
    static final EpicProgress EMPTY = new EpicProgress(0, 0, 0);

    public EpicProgress plus(Status status, long count) {
        return switch (status) {
            case NEW -> new EpicProgress(fresh + count, inProgress, done);
            case IN_PROGRESS -> new EpicProgress(fresh, inProgress + count, done);
            case DONE -> new EpicProgress(fresh, inProgress, done + count);
        };
    }

    public long total() {
        return fresh + inProgress + done;
    }

    public Status status() {
        if (fresh == total()) {
            return Status.NEW;
        }
        return done == total() ? Status.DONE : Status.IN_PROGRESS;
    }
}
