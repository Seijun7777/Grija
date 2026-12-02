package grija.com.model;

import java.time.LocalDateTime;

public class User {

    private final long id;
    private final String name;
    private final String email;
    private final String password;
    private final LocalDateTime createdAt;

    // only builder can make user
    private User(Builder b) {
        this.id = b.id;
        this.name = b.name;
        this.email = b.email;
        this.password = b.password;
        this.createdAt = b.createdAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private long id = -1; // -1 means user is not saved in db yet
        private String name;
        private String email;
        private String password;
        private LocalDateTime createdAt;

        public Builder id(long id) {
            this.id = id;
            return this;
        }

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Builder email(String email) {
            this.email = email;
            return this;
        }

        public Builder password(String password) {
            this.password = password;
            return this;
        }

        public Builder createdAt(LocalDateTime createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public User build() {
            if (name == null || name.isEmpty()) {
                throw new IllegalStateException("user must have name");
            }
            return new User(this);
        }
    }

    public long getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPassword() { return password; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    @Override
    public String toString() {
        return name + " (id " + id + ")";
    }
}