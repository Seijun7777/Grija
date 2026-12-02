package grija.com.service;

import grija.com.dao.daoIMPL.GymRepository;
import grija.com.model.UndoAction;
import grija.com.model.User;
import grija.com.model.Workout;

import java.sql.SQLException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// main logic: enroll, cancel, waiting list, undo
// singleton: all clients must see the same queues and the same undo stack
// all public methods are synchronized because many clients use one service
public class GymService {

    private static final String ENROLLED = "ENROLLED";
    private static final String WAITING = "WAITING";

    private static GymService instance;

    private final GymRepository repo = new GymRepository();
    // waiting list for every workout: workoutId -> queue (FIFO, first in first out)
    private final Map<Long, Deque<User>> queues = new HashMap<>();
    // last actions for undo (LIFO, last action on top)
    private final Deque<UndoAction> undoStack = new ArrayDeque<>();

    // private, use getInstance()
    private GymService() {
        loadQueuesFromDb();
    }

    public static synchronized GymService getInstance() {
        if (instance == null) {
            instance = new GymService();
        }
        return instance;
    }

    // after server restart we take waiting people from db again
    private void loadQueuesFromDb() {
        try {
            for (Workout w : repo.getAllWorkouts()) {
                Deque<User> q = new ArrayDeque<>(repo.getUsersByStatus(w.getId(), WAITING));
                queues.put(w.getId(), q);
            }
        } catch (SQLException e) {
            System.out.println("cant load queues: " + e.getMessage());
        }
    }

    // if workout has no queue yet, make new empty one
    private Deque<User> getQueue(long workoutId) {
        return queues.computeIfAbsent(workoutId, id -> new ArrayDeque<>());
    }

    private void removeFromQueue(long workoutId, long userId) {
        getQueue(workoutId).removeIf(u -> u.getId() == userId);
    }

    public synchronized String registerUser(String name, String email, String password) {
        // these symbols are used in our protocol, so name cant have them
        if (name.matches(".*[;:,#|].*")) {
            return "ERROR: name has wrong symbols";
        }
        try {
            User user = repo.createUser(name, email, password);
            return "OK: registered user id = " + user.getId();
        } catch (SQLException e) {
            return "ERROR: " + e.getMessage();
        }
    }

    public synchronized String enroll(long userId, long workoutId) {
        try {
            User user = repo.findUserById(userId);
            Workout workout = repo.findWorkoutById(workoutId);
            if (user == null || workout == null) {
                return "ERROR: user or workout not found";
            }
            if (repo.getBookingStatus(userId, workoutId) != null) {
                return "ERROR: user is already booked on this workout";
            }

            String status;
            if (repo.countEnrolled(workoutId) < workout.getMaxCapacity()) {
                repo.saveBooking(userId, workoutId, ENROLLED);
                status = ENROLLED;
            } else {
                // no free places, go to queue
                repo.saveBooking(userId, workoutId, WAITING);
                getQueue(workoutId).addLast(user);
                status = WAITING;
            }

            undoStack.push(new UndoAction(UndoAction.Type.ENROLL, userId, workoutId, status, -1));

            if (status.equals(ENROLLED)) {
                return "OK: " + user.getName() + " enrolled to " + workout.getTitle();
            }
            return "OK: workout is full, " + user.getName() + " added to waiting list";
        } catch (SQLException e) {
            return "ERROR: " + e.getMessage();
        }
    }

    public synchronized String cancel(long userId, long workoutId) {
        try {
            String status = repo.getBookingStatus(userId, workoutId);
            if (status == null) {
                return "ERROR: booking not found";
            }
            repo.deleteBooking(userId, workoutId);

            // user was only in queue, place in hall is not changed
            if (status.equals(WAITING)) {
                removeFromQueue(workoutId, userId);
                undoStack.push(new UndoAction(UndoAction.Type.CANCEL, userId, workoutId, WAITING, -1));
                return "OK: user removed from waiting list";
            }

            // user was in hall, so one place is free now -> first from queue takes it
            long promotedId = -1;
            String result = "OK: booking canceled";
            Deque<User> queue = getQueue(workoutId);
            if (!queue.isEmpty()) {
                User next = queue.pollFirst();
                repo.saveBooking(next.getId(), workoutId, ENROLLED);
                promotedId = next.getId();
                result = "OK: booking canceled, " + next.getName() + " moved from waiting list to hall";
            }

            undoStack.push(new UndoAction(UndoAction.Type.CANCEL, userId, workoutId, ENROLLED, promotedId));
            return result;
        } catch (SQLException e) {
            return "ERROR: " + e.getMessage();
        }
    }

    public synchronized String undoLastAction() {
        if (undoStack.isEmpty()) {
            return "ERROR: nothing to undo";
        }
        UndoAction action = undoStack.pop();
        long userId = action.getUserId();
        long workoutId = action.getWorkoutId();

        try {
            if (action.getType() == UndoAction.Type.ENROLL) {
                // undo enroll = just delete this booking
                repo.deleteBooking(userId, workoutId);
                if (action.getStatus().equals(WAITING)) {
                    removeFromQueue(workoutId, userId);
                }
                return "OK: undo enroll done";
            }

            // undo cancel:
            // 1) if somebody was moved from queue, put him back to first place in queue
            if (action.getPromotedUserId() != -1) {
                User promoted = repo.findUserById(action.getPromotedUserId());
                repo.saveBooking(promoted.getId(), workoutId, WAITING);
                getQueue(workoutId).addFirst(promoted);
            }
            // 2) return user with the same status he had before
            User user = repo.findUserById(userId);
            repo.saveBooking(userId, workoutId, action.getStatus());
            if (action.getStatus().equals(WAITING)) {
                getQueue(workoutId).addLast(user);
            }
            return "OK: undo cancel done";
        } catch (SQLException e) {
            return "ERROR: " + e.getMessage();
        }
    }

    // format of one line: id;title;coach;enrolled;max;waiting;time
    public synchronized String listWorkouts() {
        try {
            StringBuilder sb = new StringBuilder();
            for (Workout w : repo.getAllWorkouts()) {
                int enrolled = repo.countEnrolled(w.getId());
                int waiting = getQueue(w.getId()).size();
                sb.append(w.getId()).append(";")
                        .append(w.getTitle()).append(";")
                        .append(w.getCoachName()).append(";")
                        .append(enrolled).append(";")
                        .append(w.getMaxCapacity()).append(";")
                        .append(waiting).append(";")
                        .append(w.getScheduledAt()).append("\n");
            }
            return sb.toString().trim();
        } catch (SQLException e) {
            return "ERROR: " + e.getMessage();
        }
    }

    // format of one line: id;name
    public synchronized String listUsers() {
        try {
            StringBuilder sb = new StringBuilder();
            for (User u : repo.getAllUsers()) {
                sb.append(u.getId()).append(";").append(u.getName()).append("\n");
            }
            return sb.toString().trim();
        } catch (SQLException e) {
            return "ERROR: " + e.getMessage();
        }
    }

    // format: id:name,id:name,#id:name,   (before # in hall, after # in queue)
    public synchronized String getWorkoutDetails(long workoutId) {
        try {
            List<User> enrolled = repo.getUsersByStatus(workoutId, ENROLLED);
            List<User> waiting = repo.getUsersByStatus(workoutId, WAITING);

            StringBuilder sb = new StringBuilder();
            for (User u : enrolled) {
                sb.append(u.getId()).append(":").append(u.getName()).append(",");
            }
            sb.append("#");
            for (User u : waiting) {
                sb.append(u.getId()).append(":").append(u.getName()).append(",");
            }
            return sb.toString();
        } catch (SQLException e) {
            return "ERROR: " + e.getMessage();
        }
    }
}