import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;

import java.time.*;
import java.time.format.TextStyle;
import java.util.Locale;

public class AddEventDialog extends Dialog<Event> {

    public AddEventDialog(YearMonth defaultMonth) {
        setTitle("Add Event");

        ButtonType addBtn = new ButtonType("Add", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().addAll(addBtn, ButtonType.CANCEL);

        TextField topicField = new TextField();
        topicField.setPromptText("e.g., MATH3080");

        ComboBox<Month> monthBox = new ComboBox<>(FXCollections.observableArrayList(Month.values()));
        monthBox.getSelectionModel().select(defaultMonth.getMonth());

        ComboBox<Integer> yearBox = new ComboBox<>();
        int y = defaultMonth.getYear();
        yearBox.setItems(FXCollections.observableArrayList(y - 2, y - 1, y, y + 1, y + 2));
        yearBox.getSelectionModel().select(Integer.valueOf(y));

        ComboBox<Integer> dayBox = new ComboBox<>();
        Runnable refreshDays = () -> {
            Month m = monthBox.getValue();
            Integer yy = yearBox.getValue();
            if (m == null || yy == null) return;
            int max = YearMonth.of(yy, m).lengthOfMonth();
            Integer prev = dayBox.getValue();
            dayBox.setItems(FXCollections.observableArrayList());
            for (int i = 1; i <= max; i++) dayBox.getItems().add(i);
            if (prev != null && prev <= max) dayBox.getSelectionModel().select(prev);
            else dayBox.getSelectionModel().select(1);
        };
        monthBox.valueProperty().addListener((a,b,c)-> refreshDays.run());
        yearBox.valueProperty().addListener((a,b,c)-> refreshDays.run());
        refreshDays.run();
        dayBox.getSelectionModel().select(Integer.valueOf(Math.min(LocalDate.now().getDayOfMonth(), dayBox.getItems().size())));

        ComboBox<Integer> hourBox = new ComboBox<>();
        for (int i = 1; i <= 12; i++) hourBox.getItems().add(i);
        hourBox.getSelectionModel().select(Integer.valueOf(11));

        ComboBox<Integer> minuteBox = new ComboBox<>();
        for (int i = 0; i <= 59; i++) minuteBox.getItems().add(i);
        minuteBox.getSelectionModel().select(Integer.valueOf(59));

        ComboBox<String> ampmBox = new ComboBox<>(FXCollections.observableArrayList("AM", "PM"));
        ampmBox.getSelectionModel().select("PM");

        ComboBox<EventType> typeBox = new ComboBox<>(FXCollections.observableArrayList(EventType.values()));
        typeBox.getSelectionModel().select(EventType.ASSIGNMENT);

        Spinner<Integer> prioritySpinner = new Spinner<>(0, 10, 0);
        prioritySpinner.setEditable(true);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(14));

        grid.add(new Label("Class Name"), 0, 0);
        grid.add(topicField, 1, 0, 3, 1);

        grid.add(new Label("Due Date"), 0, 1);
        grid.add(monthBox, 1, 1);
        grid.add(dayBox, 2, 1);
        grid.add(yearBox, 3, 1);

        grid.add(new Label("Due Time"), 0, 2);
        grid.add(hourBox, 1, 2);
        grid.add(minuteBox, 2, 2);
        grid.add(ampmBox, 3, 2);

        grid.add(new Label("Type"), 0, 3);
        grid.add(typeBox, 1, 3);

        grid.add(new Label("Priority"), 2, 3);
        grid.add(prioritySpinner, 3, 3);

        getDialogPane().setContent(grid);

        Node okNode = getDialogPane().lookupButton(addBtn);
        okNode.disableProperty().bind(topicField.textProperty().isEmpty()
                .or(monthBox.valueProperty().isNull())
                .or(dayBox.valueProperty().isNull())
                .or(yearBox.valueProperty().isNull())
                .or(hourBox.valueProperty().isNull())
                .or(minuteBox.valueProperty().isNull())
                .or(ampmBox.valueProperty().isNull())
                .or(typeBox.valueProperty().isNull()));

        setResultConverter(bt -> {
            if (bt != addBtn) return null;

            String topic = topicField.getText().trim();
            Month m = monthBox.getValue();
            int day = dayBox.getValue();
            int year = yearBox.getValue();

            int hour12 = hourBox.getValue();
            int min = minuteBox.getValue();
            String ap = ampmBox.getValue();
            int hour24 = hour12 % 12;
            if ("PM".equals(ap)) hour24 += 12;

            LocalDate date = LocalDate.of(year, m, day);
            LocalTime time = LocalTime.of(hour24, min);
            EventType type = typeBox.getValue();
            int pri = prioritySpinner.getValue();

            return new Event(topic, type, date, time, pri, false);
        });
    }

    public static String monthLabel(Month m) {
        return m.getDisplayName(TextStyle.FULL, Locale.getDefault());
    }
}