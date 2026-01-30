import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

public class AddClassDialog extends Dialog<ClassItem> {

    private final TextField courseNameField = new TextField();
    private final TextField courseCodeField = new TextField();
    private final TextField fullNameField   = new TextField();
    private final TextField crnField        = new TextField();

    private final TextArea detailsArea      = new TextArea();

    private final CheckBox onlineCheck      = new CheckBox("Online (no meeting time)");

    private final CheckBox monCheck = new CheckBox("Mon");
    private final CheckBox tueCheck = new CheckBox("Tue");
    private final CheckBox wedCheck = new CheckBox("Wed");
    private final CheckBox thuCheck = new CheckBox("Thu");
    private final CheckBox friCheck = new CheckBox("Fri");

    private final ComboBox<Integer> startHourBox = new ComboBox<>();
    private final ComboBox<Integer> startMinBox  = new ComboBox<>();
    private final ComboBox<String>  startAmPmBox = new ComboBox<>();

    private final ComboBox<Integer> endHourBox = new ComboBox<>();
    private final ComboBox<Integer> endMinBox  = new ComboBox<>();
    private final ComboBox<String>  endAmPmBox = new ComboBox<>();

    public AddClassDialog() {
        this(null);
    }

    public AddClassDialog(ClassItem existing) {
        setTitle(existing == null ? "Add Class" : "Edit Class");

        ButtonType addBtn = new ButtonType(existing == null ? "Add" : "Save", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, addBtn);

        // inputs sizing
        courseNameField.setPrefColumnCount(24);
        courseCodeField.setPrefColumnCount(24);
        fullNameField.setPrefColumnCount(24);
        crnField.setPrefColumnCount(24);

        courseNameField.setPromptText("e.g., MATH");
        courseCodeField.setPromptText("e.g., 3086");
        fullNameField.setPromptText("Optional full title");
        crnField.setPromptText("e.g., 12345");

        // FORCE COURSE NAME UPPERCASE (real-time)
        courseNameField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal == null) return;
            String up = newVal.toUpperCase();
            if (!newVal.equals(up)) {
                int caret = courseNameField.getCaretPosition();
                courseNameField.setText(up);
                courseNameField.positionCaret(Math.min(caret, up.length()));
            }
        });

        detailsArea.setPromptText("Additional details...");
        detailsArea.setPrefRowCount(3);
        detailsArea.setWrapText(true);

        // time pickers
        startHourBox.setItems(FXCollections.observableArrayList(hours12()));
        endHourBox.setItems(FXCollections.observableArrayList(hours12()));

        startMinBox.setItems(FXCollections.observableArrayList(mins5()));
        endMinBox.setItems(FXCollections.observableArrayList(mins5()));

        startAmPmBox.setItems(FXCollections.observableArrayList("AM", "PM"));
        endAmPmBox.setItems(FXCollections.observableArrayList("AM", "PM"));

        // defaults
        startHourBox.setValue(9);
        startMinBox.setValue(0);
        startAmPmBox.setValue("AM");

        endHourBox.setValue(10);
        endMinBox.setValue(0);
        endAmPmBox.setValue("AM");

        GridPane gp = new GridPane();
        gp.setHgap(14);
        gp.setVgap(14);
        gp.setPadding(new Insets(16));

        gp.add(new Label("Course Name"), 0, 0);
        gp.add(courseNameField, 1, 0);

        gp.add(new Label("Course Code"), 0, 1);
        gp.add(courseCodeField, 1, 1);

        gp.add(new Label("Full Name"), 0, 2);
        gp.add(fullNameField, 1, 2);

        gp.add(new Label("CRN"), 0, 3);
        gp.add(crnField, 1, 3);

        gp.add(onlineCheck, 1, 4);

        gp.add(new Label("Days"), 0, 5);
        gp.add(new HBox(10, monCheck, tueCheck, wedCheck, thuCheck, friCheck), 1, 5);

        gp.add(new Label("Start"), 0, 6);
        gp.add(new HBox(10, startHourBox, startMinBox, startAmPmBox), 1, 6);

        gp.add(new Label("End"), 0, 7);
        gp.add(new HBox(10, endHourBox, endMinBox, endAmPmBox), 1, 7);

        gp.add(new Label("Additional Details"), 0, 8);
        gp.add(detailsArea, 1, 8);

        getDialogPane().setContent(gp);

        // online disables schedule controls
        Runnable syncOnline = () -> {
            boolean on = onlineCheck.isSelected();
            monCheck.setDisable(on);
            tueCheck.setDisable(on);
            wedCheck.setDisable(on);
            thuCheck.setDisable(on);
            friCheck.setDisable(on);

            startHourBox.setDisable(on);
            startMinBox.setDisable(on);
            startAmPmBox.setDisable(on);
            endHourBox.setDisable(on);
            endMinBox.setDisable(on);
            endAmPmBox.setDisable(on);
        };
        onlineCheck.selectedProperty().addListener((obs, o, n) -> syncOnline.run());
        syncOnline.run();

        // prefill if editing
        if (existing != null) {
            courseNameField.setText(nz(existing.CourseName));
            courseCodeField.setText(nz(existing.CourseCode));
            fullNameField.setText(nz(existing.CourseFullName));
            crnField.setText(existing.CRN == 0 ? "" : String.valueOf(existing.CRN));
            onlineCheck.setSelected(existing.online);

            if (existing.days != null) {
                monCheck.setSelected(existing.days.contains(DayOfWeek.MONDAY));
                tueCheck.setSelected(existing.days.contains(DayOfWeek.TUESDAY));
                wedCheck.setSelected(existing.days.contains(DayOfWeek.WEDNESDAY));
                thuCheck.setSelected(existing.days.contains(DayOfWeek.THURSDAY));
                friCheck.setSelected(existing.days.contains(DayOfWeek.FRIDAY));
            }

            if (existing.startTime != null) setTimePickers(existing.startTime, startHourBox, startMinBox, startAmPmBox);
            if (existing.endTime != null) setTimePickers(existing.endTime, endHourBox, endMinBox, endAmPmBox);

            detailsArea.setText(nz(existing.details));
            syncOnline.run();
        }

        Button ok = (Button) getDialogPane().lookupButton(addBtn);
        ok.disableProperty().bind(courseNameField.textProperty().isEmpty().or(courseCodeField.textProperty().isEmpty()));

        setResultConverter(bt -> {
            if (bt != addBtn) return null;

            String cn = courseNameField.getText().trim();
            String cc = courseCodeField.getText().trim();
            String cfn = fullNameField.getText().trim();

            int crn = 0;
            try { crn = Integer.parseInt(crnField.getText().trim()); } catch (Exception ignored) {}

            boolean online = onlineCheck.isSelected();

            EnumSet<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
            if (monCheck.isSelected()) days.add(DayOfWeek.MONDAY);
            if (tueCheck.isSelected()) days.add(DayOfWeek.TUESDAY);
            if (wedCheck.isSelected()) days.add(DayOfWeek.WEDNESDAY);
            if (thuCheck.isSelected()) days.add(DayOfWeek.THURSDAY);
            if (friCheck.isSelected()) days.add(DayOfWeek.FRIDAY);

            LocalTime st = online ? null : timeFromPickers(startHourBox, startMinBox, startAmPmBox);
            LocalTime et = online ? null : timeFromPickers(endHourBox, endMinBox, endAmPmBox);

            ClassItem out = new ClassItem(cn, crn, cc, cfn);
            out.online = online;
            out.days = days;
            out.startTime = st;
            out.endTime = et;
            out.details = detailsArea.getText();

            return out;
        });
    }

    private static String nz(String s) { return s == null ? "" : s; }

    private static Integer[] hours12() {
        Integer[] h = new Integer[12];
        for (int i = 0; i < 12; i++) h[i] = i + 1;
        return h;
    }

    private static Integer[] mins5() {
        Integer[] m = new Integer[12];
        for (int i = 0; i < 12; i++) m[i] = i * 5;
        return m;
    }

    private static void setTimePickers(LocalTime t, ComboBox<Integer> h, ComboBox<Integer> m, ComboBox<String> ap) {
        int hour = t.getHour();
        int minute = t.getMinute();
        boolean isAM = hour < 12;
        int hh = hour % 12; if (hh == 0) hh = 12;
        h.setValue(hh);
        m.setValue(minute - (minute % 5));
        ap.setValue(isAM ? "AM" : "PM");
    }

    private static LocalTime timeFromPickers(ComboBox<Integer> h, ComboBox<Integer> m, ComboBox<String> ap) {
        int hh = h.getValue() == null ? 9 : h.getValue();
        int mm = m.getValue() == null ? 0 : m.getValue();
        String a = ap.getValue() == null ? "AM" : ap.getValue();

        int hour24 = hh % 12;
        if ("PM".equals(a)) hour24 += 12;

        return LocalTime.of(hour24, mm);
    }
}
