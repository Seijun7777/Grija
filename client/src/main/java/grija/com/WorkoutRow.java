package grija.com;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

// one row in the table on client
public class WorkoutRow {

    private final long id;
    private final StringProperty title = new SimpleStringProperty();
    private final StringProperty coach = new SimpleStringProperty();
    private final StringProperty places = new SimpleStringProperty();
    private final IntegerProperty waiting = new SimpleIntegerProperty();
    private final StringProperty time = new SimpleStringProperty();

    public WorkoutRow(long id, String title, String coach, int enrolled, int max, int waiting, String time) {
        this.id = id;
        this.title.set(title);
        this.coach.set(coach);
        this.places.set(enrolled + " / " + max);
        this.waiting.set(waiting);
        this.time.set(time.replace("T", " "));
    }

    public long getId() { return id; }
    public StringProperty titleProperty() { return title; }
    public StringProperty coachProperty() { return coach; }
    public StringProperty placesProperty() { return places; }
    public IntegerProperty waitingProperty() { return waiting; }
    public StringProperty timeProperty() { return time; }
}