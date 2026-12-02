package grija.com.model;

// one action that we can undo later
public class UndoAction {

    public enum Type { ENROLL, CANCEL }

    private Type type;
    private long userId;
    private long workoutId;
    private String status;        // ENROLL: status user got, CANCEL: status user had before cancel
    private long promotedUserId;  // who was moved from queue to hall after cancel, -1 if nobody

    public UndoAction(Type type, long userId, long workoutId, String status, long promotedUserId) {
        this.type = type;
        this.userId = userId;
        this.workoutId = workoutId;
        this.status = status;
        this.promotedUserId = promotedUserId;
    }

    public Type getType() { return type; }
    public long getUserId() { return userId; }
    public long getWorkoutId() { return workoutId; }
    public String getStatus() { return status; }
    public long getPromotedUserId() { return promotedUserId; }
}