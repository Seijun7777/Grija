package grija.com.dao.daoIMPL;

import grija.com.dao.DatabaseConnection;
import grija.com.model.User;
import grija.com.model.Workout;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

// all work with database is here
public class GymRepository {

    // ---------- users ----------

    public User createUser(String name, String email, String password) throws SQLException {
        String sql = "INSERT INTO users (name, email, password_hash) VALUES (?, ?, ?)";
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement st = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            st.setString(1, name);
            st.setString(2, email);
            st.setString(3, password);
            st.executeUpdate();

            try (ResultSet keys = st.getGeneratedKeys()) {
                if (keys.next()) {
                    return User.builder()
                            .id(keys.getLong(1))
                            .name(name)
                            .email(email)
                            .password(password)
                            .build();
                }
            }
        }
        throw new SQLException("user was not created");
    }

    public User findUserById(long id) throws SQLException {
        String sql = "SELECT * FROM users WHERE id = ?";
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement st = conn.prepareStatement(sql)) {
            st.setLong(1, id);
            try (ResultSet rs = st.executeQuery()) {
                if (rs.next()) return readUser(rs);
            }
        }
        return null;
    }

    public List<User> getAllUsers() throws SQLException {
        List<User> users = new ArrayList<>();
        String sql = "SELECT * FROM users ORDER BY id";
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement st = conn.prepareStatement(sql);
             ResultSet rs = st.executeQuery()) {
            while (rs.next()) {
                users.add(readUser(rs));
            }
        }
        return users;
    }

    // ---------- workouts ----------

    public Workout findWorkoutById(long id) throws SQLException {
        String sql = "SELECT * FROM workouts WHERE id = ?";
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement st = conn.prepareStatement(sql)) {
            st.setLong(1, id);
            try (ResultSet rs = st.executeQuery()) {
                if (rs.next()) return readWorkout(rs);
            }
        }
        return null;
    }

    public List<Workout> getAllWorkouts() throws SQLException {
        List<Workout> list = new ArrayList<>();
        String sql = "SELECT * FROM workouts ORDER BY scheduled_at";
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement st = conn.prepareStatement(sql);
             ResultSet rs = st.executeQuery()) {
            while (rs.next()) {
                list.add(readWorkout(rs));
            }
        }
        return list;
    }

    // ---------- bookings ----------

    public int countEnrolled(long workoutId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM bookings WHERE workout_id = ? AND status = 'ENROLLED'";
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement st = conn.prepareStatement(sql)) {
            st.setLong(1, workoutId);
            try (ResultSet rs = st.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        return 0;
    }

    // returns ENROLLED / WAITING, or null if user has no booking on this workout
    public String getBookingStatus(long userId, long workoutId) throws SQLException {
        String sql = "SELECT status FROM bookings WHERE user_id = ? AND workout_id = ?";
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement st = conn.prepareStatement(sql)) {
            st.setLong(1, userId);
            st.setLong(2, workoutId);
            try (ResultSet rs = st.executeQuery()) {
                if (rs.next()) return rs.getString("status");
            }
        }
        return null;
    }

    // insert new booking, if it already exists just change status
    public void saveBooking(long userId, long workoutId, String status) throws SQLException {
        String sql = "INSERT INTO bookings (user_id, workout_id, status) VALUES (?, ?, ?) " +
                "ON DUPLICATE KEY UPDATE status = VALUES(status)";
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement st = conn.prepareStatement(sql)) {
            st.setLong(1, userId);
            st.setLong(2, workoutId);
            st.setString(3, status);
            st.executeUpdate();
        }
    }

    public boolean deleteBooking(long userId, long workoutId) throws SQLException {
        String sql = "DELETE FROM bookings WHERE user_id = ? AND workout_id = ?";
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement st = conn.prepareStatement(sql)) {
            st.setLong(1, userId);
            st.setLong(2, workoutId);
            return st.executeUpdate() > 0;
        }
    }

    // users of one workout with some status, oldest booking first
    public List<User> getUsersByStatus(long workoutId, String status) throws SQLException {
        List<User> users = new ArrayList<>();
        String sql = "SELECT u.* FROM users u JOIN bookings b ON u.id = b.user_id " +
                "WHERE b.workout_id = ? AND b.status = ? ORDER BY b.created_at";
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement st = conn.prepareStatement(sql)) {
            st.setLong(1, workoutId);
            st.setString(2, status);
            try (ResultSet rs = st.executeQuery()) {
                while (rs.next()) {
                    users.add(readUser(rs));
                }
            }
        }
        return users;
    }

    // ---------- helpers ----------

    private User readUser(ResultSet rs) throws SQLException {
        Timestamp created = rs.getTimestamp("created_at");
        return User.builder()
                .id(rs.getLong("id"))
                .name(rs.getString("name"))
                .email(rs.getString("email"))
                .password(rs.getString("password_hash"))
                .createdAt(created != null ? created.toLocalDateTime() : null)
                .build();
    }

    private Workout readWorkout(ResultSet rs) throws SQLException {
        Timestamp time = rs.getTimestamp("scheduled_at");
        return Workout.builder()
                .id(rs.getLong("id"))
                .title(rs.getString("title"))
                .coachName(rs.getString("coach_name"))
                .maxCapacity(rs.getInt("max_capacity"))
                .scheduledAt(time != null ? time.toLocalDateTime() : null)
                .build();
    }
}