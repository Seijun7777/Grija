package grija.com.app;

import grija.com.GymSocketClient;
import grija.com.WorkoutRow;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class GymFxApp extends Application {

    // small class for user in combobox and lists
    public static class UserItem {
        long id;
        String name;

        UserItem(long id, String name) {
            this.id = id;
            this.name = name;
        }

        @Override
        public String toString() {
            return name + " (ID: " + id + ")";
        }
    }

    private final GymSocketClient client = new GymSocketClient();

    private final ObservableList<WorkoutRow> workouts = FXCollections.observableArrayList();
    private final ObservableList<UserItem> users = FXCollections.observableArrayList();
    private final ObservableList<UserItem> enrolled = FXCollections.observableArrayList();
    private final ObservableList<UserItem> waiting = FXCollections.observableArrayList();

    private TableView<WorkoutRow> table;
    private ComboBox<UserItem> userBox;
    private ListView<UserItem> enrolledView;
    private ListView<UserItem> waitingView;
    private Label status;

    @Override
    public void start(Stage stage) {
        // ----- top panel: new client + enroll -----
        TextField nameField = new TextField();
        nameField.setPromptText("Client name");
        nameField.setPrefWidth(180);

        Button addBtn = new Button("Add client");

        userBox = new ComboBox<>(users);
        userBox.setPromptText("Select client");
        userBox.setPrefWidth(200);

        Button enrollBtn = new Button("Enroll");

        HBox top = new HBox(10,
                new Label("New:"), nameField, addBtn,
                new Separator(Orientation.VERTICAL),
                new Label("Client:"), userBox, enrollBtn);
        top.setAlignment(Pos.CENTER_LEFT);
        top.setPadding(new Insets(10));

        // ----- center: table of workouts -----
        table = new TableView<>(workouts);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        TableColumn<WorkoutRow, String> titleCol = new TableColumn<>("Workout");
        titleCol.setCellValueFactory(c -> c.getValue().titleProperty());

        TableColumn<WorkoutRow, String> coachCol = new TableColumn<>("Coach");
        coachCol.setCellValueFactory(c -> c.getValue().coachProperty());

        TableColumn<WorkoutRow, String> timeCol = new TableColumn<>("Time");
        timeCol.setCellValueFactory(c -> c.getValue().timeProperty());

        TableColumn<WorkoutRow, String> placesCol = new TableColumn<>("Places");
        placesCol.setCellValueFactory(c -> c.getValue().placesProperty());

        TableColumn<WorkoutRow, Number> waitCol = new TableColumn<>("Waiting");
        waitCol.setCellValueFactory(c -> c.getValue().waitingProperty());

        table.getColumns().addAll(titleCol, coachCol, timeCol, placesCol, waitCol);

        // when workout is selected show who is in hall and in queue
        table.getSelectionModel().selectedItemProperty().addListener((obs, oldRow, newRow) -> {
            if (newRow != null) loadDetails(newRow.getId());
        });

        // ----- right panel: hall, queue, buttons -----
        enrolledView = new ListView<>(enrolled);
        enrolledView.setPrefHeight(160);

        waitingView = new ListView<>(waiting);
        waitingView.setPrefHeight(140);

        // only one person can be selected in both lists, otherwise we dont know whom to remove
        enrolledView.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> {
            if (b != null) waitingView.getSelectionModel().clearSelection();
        });
        waitingView.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> {
            if (b != null) enrolledView.getSelectionModel().clearSelection();
        });

        Button removeBtn = new Button("Remove selected");
        removeBtn.setMaxWidth(Double.MAX_VALUE);

        Button undoBtn = new Button("Undo last action");
        undoBtn.setMaxWidth(Double.MAX_VALUE);

        VBox right = new VBox(8,
                new Label("In the hall:"), enrolledView,
                new Label("Waiting list:"), waitingView,
                removeBtn, new Separator(), undoBtn);
        right.setPadding(new Insets(10));
        right.setPrefWidth(260);

        // ----- bottom: status line -----
        status = new Label("Ready");
        status.setPadding(new Insets(6, 10, 6, 10));

        BorderPane root = new BorderPane();
        root.setTop(top);
        root.setCenter(table);
        root.setRight(right);
        root.setBottom(status);

        // ----- buttons -----
        addBtn.setOnAction(e -> {
            String name = nameField.getText().trim();
            if (name.isEmpty()) {
                status.setText("Enter client name");
                return;
            }
            // server splits by spaces, so change them to _
            String safeName = name.replace(" ", "_");
            // email is made automatic, we dont need real one here
            String email = safeName.toLowerCase() + System.currentTimeMillis() + "@gym.uz";
            runInBackground(() -> {
                String answer = client.sendCommand("REGISTER " + safeName + " " + email + " 1234");
                Platform.runLater(() -> {
                    status.setText(answer);
                    nameField.clear();
                    loadUsers(true);
                });
            });
        });

        enrollBtn.setOnAction(e -> {
            WorkoutRow w = table.getSelectionModel().getSelectedItem();
            UserItem u = userBox.getValue();
            if (w == null || u == null) {
                status.setText("Select client and workout");
                return;
            }
            runInBackground(() -> {
                String answer = client.sendCommand("ENROLL " + u.id + " " + w.getId());
                Platform.runLater(() -> {
                    status.setText(answer);
                    loadWorkouts(w.getId());
                });
            });
        });

        removeBtn.setOnAction(e -> {
            WorkoutRow w = table.getSelectionModel().getSelectedItem();
            UserItem u = enrolledView.getSelectionModel().getSelectedItem();
            if (u == null) u = waitingView.getSelectionModel().getSelectedItem();

            if (w == null || u == null) {
                status.setText("Select a person in the list on the right");
                return;
            }
            long userId = u.id;
            runInBackground(() -> {
                String answer = client.sendCommand("CANCEL " + userId + " " + w.getId());
                Platform.runLater(() -> {
                    status.setText(answer);
                    loadWorkouts(w.getId());
                });
            });
        });

        undoBtn.setOnAction(e -> {
            WorkoutRow w = table.getSelectionModel().getSelectedItem();
            long selectedId = (w != null) ? w.getId() : -1;
            runInBackground(() -> {
                String answer = client.sendCommand("UNDO");
                Platform.runLater(() -> {
                    status.setText(answer);
                    loadWorkouts(selectedId);
                });
            });
        });

        stage.setTitle("Gym Queue");
        stage.setScene(new Scene(root, 960, 540));
        stage.setOnCloseRequest(e -> client.close());
        stage.show();

        // connect to server not in ui thread
        runInBackground(() -> {
            try {
                client.connect("localhost", 8080);
                Platform.runLater(() -> {
                    loadUsers(false);
                    loadWorkouts(-1);
                });
            } catch (Exception ex) {
                Platform.runLater(() -> status.setText("No connection to server, start Server first"));
            }
        });
    }

    // answer from server: "id;name | id;name | ..."
    private void loadUsers(boolean selectLast) {
        runInBackground(() -> {
            String answer = client.sendCommand("USERS");
            Platform.runLater(() -> {
                users.clear();
                if (answer.isEmpty() || answer.startsWith("ERROR")) return;

                for (String line : answer.split(" \\| ")) {
                    String[] p = line.split(";");
                    if (p.length >= 2) {
                        users.add(new UserItem(Long.parseLong(p[0]), p[1]));
                    }
                }
                if (selectLast && !users.isEmpty()) {
                    userBox.setValue(users.get(users.size() - 1));
                }
            });
        });
    }

    // answer from server: "id;title;coach;enrolled;max;waiting;time | ..."
    private void loadWorkouts(long selectId) {
        runInBackground(() -> {
            String answer = client.sendCommand("LIST");
            Platform.runLater(() -> {
                workouts.clear();
                if (answer.isEmpty() || answer.startsWith("ERROR")) return;

                WorkoutRow toSelect = null;
                for (String line : answer.split(" \\| ")) {
                    String[] c = line.split(";");
                    if (c.length < 7) continue;
                    WorkoutRow row = new WorkoutRow(Long.parseLong(c[0]), c[1], c[2],
                            Integer.parseInt(c[3]), Integer.parseInt(c[4]), Integer.parseInt(c[5]), c[6]);
                    workouts.add(row);
                    if (row.getId() == selectId) toSelect = row;
                }

                // select row -> listener on table will load details itself
                if (toSelect != null) {
                    table.getSelectionModel().select(toSelect);
                } else if (!workouts.isEmpty()) {
                    table.getSelectionModel().selectFirst();
                }
            });
        });
    }

    // answer from server: "id:name,id:name,#id:name,"
    private void loadDetails(long workoutId) {
        runInBackground(() -> {
            String answer = client.sendCommand("DETAILS " + workoutId);
            Platform.runLater(() -> {
                enrolled.clear();
                waiting.clear();
                if (answer.startsWith("ERROR") || !answer.contains("#")) return;

                String[] parts = answer.split("#", -1);
                fillList(parts[0], enrolled);
                fillList(parts[1], waiting);
            });
        });
    }

    private void fillList(String text, ObservableList<UserItem> list) {
        for (String item : text.split(",")) {
            String[] p = item.split(":");
            if (p.length == 2) {
                list.add(new UserItem(Long.parseLong(p[0]), p[1]));
            }
        }
    }

    // all network calls go in new thread so window dont freeze
    private void runInBackground(Runnable task) {
        Thread t = new Thread(task);
        t.setDaemon(true);
        t.start();
    }

    public static void main(String[] args) {
        launch(args);
    }
}