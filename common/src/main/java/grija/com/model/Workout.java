package grija.com.model;

import java.time.LocalDateTime;

public class Workout {

    private final long id;
    private final String title;
    private final String coachName;
    private final int maxCapacity;
    private final LocalDateTime scheduledAt;

    // only builder can make workout
    private Workout(Builder b) {
        this.id = b.id;
        this.title = b.title;
        this.coachName = b.coachName;
        this.maxCapacity = b.maxCapacity;
        this.scheduledAt = b.scheduledAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private long id = -1; // -1 means workout is not saved in db yet
        private String title;
        private String coachName;
        private int maxCapacity;
        private LocalDateTime scheduledAt;

        public Builder id(long id) {
            this.id = id;
            return this;
        }

        public Builder title(String title) {
            this.title = title;
            return this;
        }

        public Builder coachName(String coachName) {
            this.coachName = coachName;
            return this;
        }

        public Builder maxCapacity(int maxCapacity) {
            this.maxCapacity = maxCapacity;
            return this;
        }

        public Builder scheduledAt(LocalDateTime scheduledAt) {
            this.scheduledAt = scheduledAt;
            return this;
        }

        public Workout build() {
            if (title == null || title.isEmpty()) {
                throw new IllegalStateException("workout must have title");
            }
            if (maxCapacity <= 0) {
                throw new IllegalStateException("max capacity must be more than 0");
            }
            return new Workout(this);
        }
    }

    public long getId() { return id; }
    public String getTitle() { return title; }
    public String getCoachName() { return coachName; }
    public int getMaxCapacity() { return maxCapacity; }
    public LocalDateTime getScheduledAt() { return scheduledAt; }

    @Override
    public String toString() {
        return title + " (" + coachName + ", max " + maxCapacity + ")";
    }
}