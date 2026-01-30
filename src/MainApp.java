import javafx.application.Application;
import javafx.beans.binding.Bindings;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

import java.time.YearMonth;
import java.util.Optional;

public class MainApp extends Application {

    private final EventStore eventStore = new EventStore(".planner_app", "data.txt");
    private final ClassStore classStore = new ClassStore(".planner_app", "classes.txt");

    private final ObservableList<Event> events = FXCollections.observableArrayList();
    private final ObservableList<ClassItem> classes = FXCollections.observableArrayList();

    private final BooleanProperty showCompleted = new SimpleBooleanProperty(false);

    private FilteredList<Event> filtered;
    private SortedList<Event> sorted;

    @Override
    public void start(Stage stage) {
        events.setAll(eventStore.load());
        classes.setAll(classStore.load());

        filtered = new FilteredList<>(events, e -> showCompleted.get() || !e.isCompleted());
        showCompleted.addListener((a, b, c) ->
                filtered.setPredicate(e -> showCompleted.get() || !e.isCompleted())
        );

        sorted = new SortedList<>(filtered);
        sorted.setComparator(Event::compareTo);

        YearMonth current = YearMonth.now();

        CalendarView calendarView = new CalendarView();
        calendarView.setMonth(current);
        calendarView.bind(events, filtered);

        // LIST VIEW
        ListView<Event> listView = new ListView<>(sorted);
        listView.getStyleClass().add("card");
        listView.setCellFactory(lv -> new ListCell<>() {

            private final Color[] COLORS = new Color[] {
                    Color.web("#FF3B30"),
                    Color.web("#FF9500"),
                    Color.web("#FFCC00"),
                    Color.web("#34C759"),
                    Color.web("#0A84FF"),
                    Color.web("#5856D6"),
                    Color.web("#AF52DE")
            };

            private final CheckBox done = new CheckBox();
            private final Label title = new Label();
            private final Label meta = new Label();
            private final VBox text = new VBox(3, title, meta);
            private final Region spacer = new Region();
            private final HBox root = new HBox(12, text, spacer, done);

            private final MenuItem deleteItem = new MenuItem("Delete");
            private final ContextMenu menu = new ContextMenu(deleteItem);

            {
                HBox.setHgrow(spacer, Priority.ALWAYS);
                root.setAlignment(Pos.CENTER_LEFT);
                root.setPadding(new Insets(10));

                title.setStyle("-fx-font-size: 14; -fx-font-weight: 900; -fx-text-fill: #1C1C1E;");
                meta.setStyle("-fx-opacity: 0.78; -fx-text-fill: #1C1C1E; -fx-font-weight: 700;");

                deleteItem.setOnAction(a -> {
                    Event e = getItem();
                    if (e != null) {
                        events.remove(e);
                        eventStore.save(events);
                    }
                });
            }

            @Override
            protected void updateItem(Event e, boolean empty) {
                super.updateItem(e, empty);

                if (empty || e == null) {
                    setGraphic(null);
                    setText(null);
                    setContextMenu(null);
                    return;
                }

                title.setText(e.getTopic() + " • " +
                        (e.getType() == null ? "TASK" : e.getType().toString()));
                meta.setText(
                        (e.getDueDate() == null ? "" : e.getDueDate().toString()) +
                                (e.getDueTime() == null ? "" : " @ " + e.getDueTime())
                );

                done.setSelected(e.isCompleted());
                done.setOnAction(a -> {
                    e.setCompleted(done.isSelected());
                    eventStore.save(events);
                });

                int idx = Math.floorMod((e.getType() == null ? 0 : e.getType().hashCode()), COLORS.length);
                Color c = COLORS[idx];
                root.setStyle("-fx-background-color: rgba(" +
                        (int)(c.getRed()*255) + "," +
                        (int)(c.getGreen()*255) + "," +
                        (int)(c.getBlue()*255) + ",0.10);" +
                        "-fx-background-radius: 14;");

                setGraphic(root);
                setContextMenu(menu);
            }
        });

        // WEEK VIEW
        WeekClassesView weekView = new WeekClassesView();
        weekView.bind(
                classes,
                filtered,
                cls -> { classes.remove(cls); },
                () -> classStore.save(classes),
                stage
        );

        // Month nav (kept visible in ALL views)
        Button prevMonth = new Button("‹");
        Button nextMonth = new Button("›");
        prevMonth.getStyleClass().add("ghost");
        nextMonth.getStyleClass().add("ghost");

        Label monthLabel = new Label(current.toString());
        monthLabel.setStyle("-fx-font-size: 16; -fx-font-weight: 900;");

        Runnable refreshMonthLabel = () -> monthLabel.setText(calendarView.getMonth().toString());

        // Click month text to jump back to current month
        monthLabel.setOnMouseClicked(e -> {
            calendarView.setMonth(YearMonth.now());
            refreshMonthLabel.run();
        });

        prevMonth.setOnAction(a -> {
            calendarView.setMonth(calendarView.getMonth().minusMonths(1));
            refreshMonthLabel.run();
        });

        nextMonth.setOnAction(a -> {
            calendarView.setMonth(calendarView.getMonth().plusMonths(1));
            refreshMonthLabel.run();
        });

        // Add buttons
        Button addEventBtn = new Button("Add Event");
        addEventBtn.getStyleClass().add("primary");
        addEventBtn.setOnAction(a -> {
            AddEventDialog dlg = new AddEventDialog(calendarView.getMonth());
            dlg.initOwner(stage);
            Optional<Event> out = dlg.showAndWait();
            out.ifPresent(e -> {
                events.add(e);
                eventStore.save(events);
            });
        });

        Button addClassBtn = new Button("Add Class");
        addClassBtn.getStyleClass().add("primary");
        addClassBtn.setOnAction(a -> {
            AddClassDialog dlg = new AddClassDialog();
            dlg.initOwner(stage);
            Optional<ClassItem> out = dlg.showAndWait();
            out.ifPresent(c -> {
                classes.add(c);
                classStore.save(classes);
            });
        });

        // Toggle view
        ToggleButton calBtn = new ToggleButton("Calendar");
        ToggleButton weekBtn = new ToggleButton("Week view");
        ToggleButton listBtn = new ToggleButton("List");
        calBtn.getStyleClass().add("ghost");
        weekBtn.getStyleClass().add("ghost");
        listBtn.getStyleClass().add("ghost");

        ToggleGroup group = new ToggleGroup();
        calBtn.setToggleGroup(group);
        weekBtn.setToggleGroup(group);
        listBtn.setToggleGroup(group);
        calBtn.setSelected(true);

        BorderPane root = new BorderPane();
        root.setPadding(new Insets(12));
        root.setCenter(calendarView);

        // Completed filter (list only)
        CheckBox showCompletedBox = new CheckBox("Show completed assignments");
        showCompletedBox.selectedProperty().bindBidirectional(showCompleted);
        showCompletedBox.setStyle("-fx-font-weight: 800; -fx-opacity: 0.82;");

        // Top ribbon layout
        HBox left = new HBox(10, prevMonth, monthLabel, nextMonth);
        left.setAlignment(Pos.CENTER_LEFT);

        HBox center = new HBox(10, calBtn, weekBtn, listBtn);
        center.setAlignment(Pos.CENTER);

        HBox right = new HBox(10, addClassBtn, addEventBtn);
        right.setAlignment(Pos.CENTER_RIGHT);

        Region spacerL = new Region();
        Region spacerR = new Region();
        HBox.setHgrow(spacerL, Priority.ALWAYS);
        HBox.setHgrow(spacerR, Priority.ALWAYS);

        HBox ribbon = new HBox(12, left, spacerL, center, spacerR, right);
        ribbon.getStyleClass().add("ribbon");

        // Secondary row (list only)
        HBox listRow = new HBox(10, showCompletedBox);
        listRow.setAlignment(Pos.CENTER_LEFT);
        listRow.setPadding(new Insets(6, 0, 0, 0));

        VBox top = new VBox(8, ribbon, listRow);
        root.setTop(top);

        // Mode switching
        group.selectedToggleProperty().addListener((obs, o, n) -> {
            if (n == null) return;

            // IMPORTANT: keep the date/month ribbon visible in week + list too
            left.setVisible(true);
            left.setManaged(true);

            if (n == calBtn) {
                root.setCenter(calendarView);
                listRow.setVisible(false); listRow.setManaged(false);
            } else if (n == weekBtn) {
                root.setCenter(weekView);
                listRow.setVisible(false); listRow.setManaged(false);
            } else {
                root.setCenter(listView);
                listRow.setVisible(true); listRow.setManaged(true);
            }
        });

        // Initial mode state
        listRow.setVisible(false);
        listRow.setManaged(false);

        refreshMonthLabel.run();

        // keep list size responsive
        listView.prefWidthProperty().bind(Bindings.selectDouble(root.widthProperty()));
        listView.prefHeightProperty().bind(Bindings.selectDouble(root.heightProperty()));

        Scene scene = new Scene(root, 1050, 720);
        scene.getStylesheets().add(getClass().getResource("theme.css").toExternalForm());

        stage.setScene(scene);
        stage.setTitle("Planner");
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}