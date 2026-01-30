import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.stage.Window;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

public class EditClassDialog extends Dialog<ClassItem> {

    public EditClassDialog(Window owner, ClassItem cls) {
        setTitle("Edit Class");
        initOwner(owner);

        ButtonType saveBtn = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, saveBtn);

        TextField nameTF = new TextField(nz(cls.CourseName));
        nameTF.setPromptText("e.g., MATH");

        // FORCE COURSE NAME UPPERCASE (real-time)
        nameTF.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal == null) return;
            String up = newVal.toUpperCase();
            if (!newVal.equals(up)) {
                int caret = nameTF.getCaretPosition();
                nameTF.setText(up);
                nameTF.positionCaret(Math.min(caret, up.length()));
            }
        });

        TextField codeTF = new TextField(nz(cls.CourseCode));
        codeTF.setPromptText("e.g., 3086");

        TextField fullTF = new TextField(nz(cls.CourseFullName));
        fullTF.setPromptText("Optional full title");

        TextField crnTF = new TextField(cls.CRN == 0 ? "" : String.valueOf(cls.CRN));
        crnTF.setPromptText("e.g., 12345");

        TextArea detailsTA = new TextArea(nz(getDetails(cls))); // <-- if your field name differs, fix in getDetails/setDetails
        detailsTA.setPromptText("Additional details...");
        detailsTA.setPrefRowCount(3);

        CheckBox onlineCB = new CheckBox("Online (no meeting time)");
        onlineCB.setSelected(cls.online);

        CheckBox mon = new CheckBox("Mon");
        CheckBox tue = new CheckBox("Tue");
        CheckBox wed = new CheckBox("Wed");
        CheckBox thu = new CheckBox("Thu");
        CheckBox fri = new CheckBox("Fri");

        Set<DayOfWeek> cur = (cls.days == null) ? EnumSet.noneOf(DayOfWeek.class) : EnumSet.copyOf(cls.days);
        mon.setSelected(cur.contains(DayOfWeek.MONDAY));
        tue.setSelected(cur.contains(DayOfWeek.TUESDAY));
        wed.setSelected(cur.contains(DayOfWeek.WEDNESDAY));
        thu.setSelected(cur.contains(DayOfWeek.THURSDAY));
        fri.setSelected(cur.contains(DayOfWeek.FRIDAY));

        ComboBox<Integer> sh = new ComboBox<>(FXCollections.observableArrayList(hours()));
        ComboBox<Integer> sm = new ComboBox<>(FXCollections.observableArrayList(0, 5, 10, 15, 20, 25, 30, 35, 40, 45, 50, 55));
        ComboBox<String>  sa = new ComboBox<>(FXCollections.observableArrayList("AM", "PM"));

        ComboBox<Integer> eh = new ComboBox<>(FXCollections.observableArrayList(hours()));
        ComboBox<Integer> em = new ComboBox<>(FXCollections.observableArrayList(0, 5, 10, 15, 20, 25, 30, 35, 40, 45, 50, 55));
        ComboBox<String>  ea = new ComboBox<>(FXCollections.observableArrayList("AM", "PM"));

        LocalTime st = cls.startTime == null ? LocalTime.of(9,0) : cls.startTime;
        LocalTime et = cls.endTime == null ? LocalTime.of(10,0) : cls.endTime;

        setTimePickers(st, sh, sm, sa);
        setTimePickers(et, eh, em, ea);

        // Disable schedule controls if online
        Runnable syncOnline = () -> {
            boolean on = onlineCB.isSelected();
            mon.setDisable(on); tue.setDisable(on); wed.setDisable(on); thu.setDisable(on); fri.setDisable(on);
            sh.setDisable(on); sm.setDisable(on); sa.setDisable(on);
            eh.setDisable(on); em.setDisable(on); ea.setDisable(on);
        };
        onlineCB.selectedProperty().addListener((obs, o, n) -> syncOnline.run());
        syncOnline.run();

        GridPane gp = new GridPane();
        gp.setHgap(12);
        gp.setVgap(12);
        gp.setPadding(new Insets(16));

        gp.add(new Label("Course Name"), 0, 0); gp.add(nameTF, 1, 0);
        gp.add(new Label("Course Code"), 0, 1); gp.add(codeTF, 1, 1);
        gp.add(new Label("Full Name"),   0, 2); gp.add(fullTF, 1, 2);
        gp.add(new Label("CRN"),         0, 3); gp.add(crnTF, 1, 3);

        gp.add(onlineCB, 1, 4);

        gp.add(new Label("Days"), 0, 5);
        gp.add(new javafx.scene.layout.HBox(10, mon, tue, wed, thu, fri), 1, 5);

        gp.add(new Label("Start"), 0, 6);
        gp.add(new javafx.scene.layout.HBox(10, sh, sm, sa), 1, 6);

        gp.add(new Label("End"), 0, 7);
        gp.add(new javafx.scene.layout.HBox(10, eh, em, ea), 1, 7);

        gp.add(new Label("Additional Details"), 0, 8);
        gp.add(detailsTA, 1, 8);

        GridPane.setFillWidth(nameTF, true);
        GridPane.setFillWidth(codeTF, true);
        GridPane.setFillWidth(fullTF, true);
        GridPane.setFillWidth(crnTF, true);
        detailsTA.setPrefWidth(420);

        getDialogPane().setContent(gp);

        // Basic validation
        Button save = (Button) getDialogPane().lookupButton(saveBtn);
        save.disableProperty().bind(nameTF.textProperty().isEmpty().or(codeTF.textProperty().isEmpty()));

        setResultConverter(bt -> {
            if (bt != saveBtn) return null;

            cls.CourseName = nameTF.getText().trim();
            cls.CourseCode = codeTF.getText().trim();
            cls.CourseFullName = fullTF.getText().trim();

            try {
                cls.CRN = Integer.parseInt(crnTF.getText().trim());
            } catch (Exception ignored) {
                cls.CRN = 0;
            }

            cls.online = onlineCB.isSelected();

            EnumSet<DayOfWeek> ds = EnumSet.noneOf(DayOfWeek.class);
            if (mon.isSelected()) ds.add(DayOfWeek.MONDAY);
            if (tue.isSelected()) ds.add(DayOfWeek.TUESDAY);
            if (wed.isSelected()) ds.add(DayOfWeek.WEDNESDAY);
            if (thu.isSelected()) ds.add(DayOfWeek.THURSDAY);
            if (fri.isSelected()) ds.add(DayOfWeek.FRIDAY);
            cls.days = ds;

            if (!cls.online) {
                cls.startTime = timeFromPickers(sh, sm, sa);
                cls.endTime   = timeFromPickers(eh, em, ea);
            } else {
                cls.startTime = null;
                cls.endTime = null;
            }

            setDetails(cls, detailsTA.getText()); // <-- if your field name differs, fix in getDetails/setDetails

            return cls;
        });
    }

    private static String nz(String s) { return s == null ? "" : s; }

    private static Integer[] hours() {
        Integer[] h = new Integer[12];
        for (int i = 0; i < 12; i++) h[i] = i + 1;
        return h;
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

    // ---- if your details field has a different name, fix only these two methods ----
    private static String getDetails(ClassItem c) {
        try {
            return c.details;
        } catch (Throwable ignored) {
            return "";
        }
    }
    private static void setDetails(ClassItem c, String v) {
        try {
            c.details = v;
        } catch (Throwable ignored) { }
    }
}
