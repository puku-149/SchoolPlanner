import javafx.beans.binding.Bindings;
import javafx.beans.binding.DoubleBinding;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.stage.Window;

import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.function.Consumer;

public class WeekClassesView extends BorderPane {

    private static final int START_HOUR = 6;
    private static final int END_HOUR_EXCL = 24; // 6AM -> 11PM inclusive rows (ends at 24:00)
    private static final double ROW_HEIGHT = 60;
    private static final double PIX_PER_MIN = ROW_HEIGHT / 60.0;

    private static final int MINUTES_START = START_HOUR * 60;
    private static final int MINUTES_END = END_HOUR_EXCL * 60;

    private static final String TEXT_MAIN = "#1C1C1E";
    private static final String TEXT_SUB  = "rgba(28,28,30,0.72)";

    // column tint palette (Mon..Fri)
    private static final Color[] DAY_COLS = new Color[]{
            Color.web("#FF9500"), // Mon
            Color.web("#FFCC00"), // Tue
            Color.web("#34C759"), // Wed
            Color.web("#0A84FF"), // Thu
            Color.web("#5856D6")  // Fri
    };

    // stable class block palette (independent)
    private static final Color[] CLASS_COLORS = new Color[]{
            Color.web("#0A84FF"),
            Color.web("#30D158"),
            Color.web("#FF9F0A"),
            Color.web("#BF5AF2"),
            Color.web("#FF375F"),
            Color.web("#64D2FF"),
            Color.web("#FFD60A")
    };

    private final ScrollPane scroll = new ScrollPane();
    private final GridPane grid = new GridPane();

    private final VBox timeCol = new VBox();
    private final ListView<ClassItem> onlineList = new ListView<>();

    private final Pane[] overlays = new Pane[5];

    private ObservableList<ClassItem> classes;
    private ObservableList<Event> events;
    private Consumer<ClassItem> onDeleteClass;
    private Runnable onClassesChanged;
    private Window owner;

    private LocalDate weekStart = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));

    public WeekClassesView() {
        setPadding(new Insets(12));
        setStyle("-fx-background-color: #F2F2F7;");

        scroll.setContent(grid);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");

        setCenter(scroll);
        buildSkeleton();
    }

    // MainApp should call:
    // weekView.bind(classes, filteredEvents, deleteCallback, saveCallback, stage);
    public void bind(ObservableList<ClassItem> classes,
                     ObservableList<Event> events,
                     Consumer<ClassItem> onDeleteClass,
                     Runnable onClassesChanged,
                     Window ownerWindow) {

        this.classes = classes;
        this.events = events;
        this.onDeleteClass = onDeleteClass;
        this.onClassesChanged = onClassesChanged;
        this.owner = ownerWindow;

        classes.addListener((ListChangeListener<ClassItem>) c -> rebuild());
        if (events != null) events.addListener((ListChangeListener<Event>) c -> rebuild());

        rebuild();
    }

    private void buildSkeleton() {
        grid.getChildren().clear();
        grid.getColumnConstraints().clear();
        grid.getRowConstraints().clear();
        grid.setHgap(10);

        // Responsive columns:
        // 7 columns total: time + 5 weekdays + online
        // time gets 8%, remaining 92% split evenly across 6 columns
        final double OUTER_PCT = 8.0;
        final double MAIN_PCT  = (100.0 - OUTER_PCT) / 6.0;

        ColumnConstraints cTime = new ColumnConstraints();
        cTime.setPercentWidth(OUTER_PCT);
        cTime.setHgrow(Priority.NEVER);
        grid.getColumnConstraints().add(cTime);

        for (int i = 0; i < 5; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(MAIN_PCT);
            cc.setHgrow(Priority.ALWAYS);
            grid.getColumnConstraints().add(cc);
        }

        ColumnConstraints cOnline = new ColumnConstraints();
        cOnline.setPercentWidth(MAIN_PCT);
        cOnline.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().add(cOnline);

        RowConstraints head = new RowConstraints(46);
        head.setVgrow(Priority.NEVER);
        grid.getRowConstraints().add(head);

        RowConstraints body = new RowConstraints();
        body.setVgrow(Priority.NEVER);
        grid.getRowConstraints().add(body);

        grid.add(new Region(), 0, 0);

        // headers Mon..Fri
        for (int i = 0; i < 5; i++) {
            LocalDate d = weekStart.plusDays(i);

            Label day = new Label(shortDow(d.getDayOfWeek()));
            day.setStyle("-fx-text-fill: " + TEXT_MAIN + "; -fx-font-weight: 900;");

            Label date = new Label(d.getMonthValue() + "/" + d.getDayOfMonth());
            date.setStyle("-fx-text-fill: " + TEXT_SUB + "; -fx-font-weight: 700;");

            VBox v = new VBox(2, day, date);
            v.setAlignment(Pos.CENTER);

            StackPane hdr = new StackPane(v);
            hdr.setMaxWidth(Double.MAX_VALUE);
            GridPane.setHgrow(hdr, Priority.ALWAYS);
            hdr.setPadding(new Insets(6));
            hdr.setStyle(
                    "-fx-background-color: " + rgba(DAY_COLS[i], 0.18) + ";" +
                            "-fx-background-radius: 14;" +
                            "-fx-border-color: rgba(60,60,67,0.12);" +
                            "-fx-border-radius: 14;"
            );

            grid.add(hdr, i + 1, 0);
        }

        // online header
        Label onlineHdr = new Label("Online");
        onlineHdr.setStyle("-fx-text-fill: " + TEXT_MAIN + "; -fx-font-weight: 900;");
        StackPane onlineHdrShell = new StackPane(onlineHdr);
        onlineHdrShell.setMaxWidth(Double.MAX_VALUE);
        GridPane.setHgrow(onlineHdrShell, Priority.ALWAYS);
        onlineHdrShell.setAlignment(Pos.CENTER_LEFT);
        onlineHdrShell.setPadding(new Insets(6, 10, 6, 10));
        onlineHdrShell.setStyle(
                "-fx-background-color: rgba(255,255,255,0.85);" +
                        "-fx-background-radius: 14;" +
                        "-fx-border-color: rgba(60,60,67,0.12);" +
                        "-fx-border-radius: 14;"
        );
        grid.add(onlineHdrShell, 6, 0);

        // time column
        timeCol.getChildren().clear();
        timeCol.setPadding(new Insets(8, 10, 8, 0));
        timeCol.setSpacing(0);

        for (int h = START_HOUR; h < END_HOUR_EXCL; h++) {
            Label t = new Label(formatHour(h));
            t.setMinHeight(ROW_HEIGHT);
            t.setPrefHeight(ROW_HEIGHT);
            t.setMaxHeight(ROW_HEIGHT);
            t.setAlignment(Pos.TOP_RIGHT);
            t.setPadding(new Insets(10, 6, 0, 0));
            t.setStyle("-fx-text-fill: " + TEXT_MAIN + "; -fx-opacity: 0.75; -fx-font-weight: 700;");
            timeCol.getChildren().add(t);
        }

        double bodyH = (END_HOUR_EXCL - START_HOUR) * ROW_HEIGHT + 16;

        StackPane timeShell = new StackPane(timeCol);
        timeShell.setMinHeight(bodyH);
        timeShell.setPrefHeight(bodyH);
        timeShell.setMaxHeight(bodyH);
        grid.add(timeShell, 0, 1);

        // day shells + overlays
        for (int i = 0; i < 5; i++) {
            StackPane dayShell = new StackPane();
            dayShell.setMaxWidth(Double.MAX_VALUE);
            GridPane.setHgrow(dayShell, Priority.ALWAYS);
            dayShell.setMinHeight(bodyH);
            dayShell.setPrefHeight(bodyH);
            dayShell.setMaxHeight(bodyH);

            dayShell.setStyle(
                    "-fx-background-color: " + rgba(DAY_COLS[i], 0.18) + ";" +
                            "-fx-background-radius: 16;" +
                            "-fx-border-color: rgba(60,60,67,0.12);" +
                            "-fx-border-radius: 16;"
            );

            Rectangle clip = new Rectangle();
            clip.arcWidthProperty().set(32);
            clip.arcHeightProperty().set(32);
            clip.widthProperty().bind(dayShell.widthProperty());
            clip.heightProperty().bind(dayShell.heightProperty());
            dayShell.setClip(clip);

            Pane lines = buildLines(bodyH);
            lines.setMouseTransparent(true);

            Pane overlay = new Pane();
            overlay.setPickOnBounds(false);
            overlay.prefWidthProperty().bind(dayShell.widthProperty());
            overlay.setMinHeight(bodyH);
            overlay.setPrefHeight(bodyH);
            overlay.setMaxHeight(bodyH);

            dayShell.getChildren().addAll(lines, overlay);
            overlays[i] = overlay;

            grid.add(dayShell, i + 1, 1);
        }

        // online list (editable + deletable)
        onlineList.setCellFactory(lv -> new ListCell<>() {
            private final Label title = new Label();
            private final Button del = new Button("×");
            private final Region spacer = new Region();
            private final HBox row = new HBox(8);

            {
                title.setStyle("-fx-text-fill: " + TEXT_MAIN + "; -fx-font-weight: 900;");
                title.setMaxWidth(Double.MAX_VALUE);
                title.setTextOverrun(OverrunStyle.ELLIPSIS);

                del.setStyle("-fx-background-color: transparent; -fx-text-fill: " + TEXT_MAIN + "; -fx-font-size: 14; -fx-font-weight: 900;");

                HBox.setHgrow(spacer, Priority.ALWAYS);
                row.setAlignment(Pos.CENTER_LEFT);
                row.setPadding(new Insets(6, 10, 6, 10));
                row.getChildren().addAll(title, spacer, del);

                // double-click to edit
                setOnMouseClicked(ev -> {
                    if (ev.getClickCount() == 2 && !isEmpty() && getItem() != null) {
                        editClass(getItem());
                    }
                });

                // context menu
                MenuItem miEdit = new MenuItem("Edit");
                miEdit.setOnAction(a -> { if (getItem() != null) editClass(getItem()); });

                MenuItem miDel = new MenuItem("Delete");
                miDel.setOnAction(a -> { if (getItem() != null) deleteClass(getItem()); });

                setContextMenu(new ContextMenu(miEdit, miDel));

                del.setOnAction(a -> { if (getItem() != null) deleteClass(getItem()); });
            }

            @Override
            protected void updateItem(ClassItem item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }

                // SHOW FULL NAME FIRST, FALLBACK TO CODE
                String txt = (item.CourseFullName != null && !item.CourseFullName.isBlank())
                        ? item.CourseFullName
                        : item.CourseCode;

                title.setText(txt);

                setText(null);
                setGraphic(row);
            }
        });

        onlineList.setStyle(
                "-fx-background-color: rgba(255,255,255,0.85);" +
                        "-fx-background-radius: 16;" +
                        "-fx-border-color: rgba(60,60,67,0.12);" +
                        "-fx-border-radius: 16;"
        );

        StackPane onlineShell = new StackPane(onlineList);
        onlineShell.setMaxWidth(Double.MAX_VALUE);
        GridPane.setHgrow(onlineShell, Priority.ALWAYS);
        onlineShell.setPadding(new Insets(8, 0, 8, 0));
        onlineShell.setMinHeight(bodyH);
        onlineShell.setPrefHeight(bodyH);
        onlineShell.setMaxHeight(bodyH);

        grid.add(onlineShell, 6, 1);
    }

    private void deleteClass(ClassItem cls) {
        if (onDeleteClass != null) onDeleteClass.accept(cls);
        if (onClassesChanged != null) onClassesChanged.run();
        rebuild();
    }

    private void editClass(ClassItem cls) {
        if (owner == null || cls == null) return;

        AddClassDialog dlg = new AddClassDialog(cls);
        dlg.initOwner(owner);
        Optional<ClassItem> res = dlg.showAndWait();
        if (res.isEmpty()) return;

        ClassItem upd = res.get();

        // update IN PLACE so list references stay valid
        cls.CourseName = upd.CourseName;
        cls.CourseCode = upd.CourseCode;
        cls.CourseFullName = upd.CourseFullName;
        cls.CRN = upd.CRN;
        cls.online = upd.online;
        cls.days = upd.days;
        cls.startTime = upd.startTime;
        cls.endTime = upd.endTime;
        cls.details = upd.details;

        if (onClassesChanged != null) onClassesChanged.run();
        rebuild();
    }

    private Pane buildLines(double bodyH) {
        Pane p = new Pane();
        p.setMinHeight(bodyH);
        p.setPrefHeight(bodyH);
        p.setMaxHeight(bodyH);

        int hours = END_HOUR_EXCL - START_HOUR;
        for (int i = 0; i <= hours; i++) {
            Region line = new Region();
            line.setStyle("-fx-background-color: rgba(60,60,67,0.14);");
            line.setPrefHeight(1);
            line.setLayoutY(8 + i * ROW_HEIGHT);
            line.prefWidthProperty().bind(p.widthProperty());
            p.getChildren().add(line);
        }
        return p;
    }

    private void rebuild() {
        for (int i = 0; i < 5; i++) overlays[i].getChildren().clear();
        onlineList.getItems().clear();

        if (classes == null) return;

        // online
        for (ClassItem c : classes) {
            if (c != null && c.online) onlineList.getItems().add(c);
        }

        // collect occurrences per day
        List<Occ>[] perDay = new ArrayList[5];
        for (int i = 0; i < 5; i++) perDay[i] = new ArrayList<>();

        for (ClassItem cls : classes) {
            if (cls == null) continue;
            if (cls.online) continue;
            if (cls.days == null || cls.days.isEmpty()) continue;
            if (cls.startTime == null || cls.endTime == null) continue;

            for (DayOfWeek d : cls.days) {
                int idx = mon0(d);
                if (idx < 0 || idx > 4) continue;
                perDay[idx].add(new Occ(cls, cls.startTime, cls.endTime));
            }
        }

        Map<ClassItem, Integer> stableColor = new HashMap<>();
        for (ClassItem c : classes) stableColor.put(c, stableColorIndex(c));

        // layout per day
        for (int day = 0; day < 5; day++) {
            List<Occ> occs = perDay[day];
            if (occs.isEmpty()) continue;

            layoutOverlaps(occs);

            Pane overlay = overlays[day];

            for (Occ o : occs) {
                Region block = classBlock(o.cls, stableColor.getOrDefault(o.cls, 0));

                int sMin = clampMinute(o.start);
                int eMin = clampMinute(o.end);
                if (eMin <= sMin) eMin = Math.min(MINUTES_END, sMin + 30);

                double y = 8 + (sMin - MINUTES_START) * PIX_PER_MIN;
                double h = Math.max(26, (eMin - sMin) * PIX_PER_MIN);

                DoubleBinding fullW = Bindings.createDoubleBinding(
                        () -> Math.max(0, overlay.getWidth()),
                        overlay.widthProperty()
                );

                DoubleBinding w = Bindings.createDoubleBinding(
                        () -> {
                            double usable = Math.max(0, fullW.get() - 16);
                            double per = usable / Math.max(1, o.colCount);
                            return Math.max(72, per - 8);
                        },
                        fullW
                );

                DoubleBinding x = Bindings.createDoubleBinding(
                        () -> {
                            double usable = Math.max(0, fullW.get() - 16);
                            double per = usable / Math.max(1, o.colCount);
                            return 8 + (per * o.colIndex);
                        },
                        fullW
                );

                block.setLayoutY(y);
                block.setMinHeight(h);
                block.setPrefHeight(h);
                block.setMaxHeight(h);

                block.prefWidthProperty().bind(w);
                block.maxWidthProperty().bind(w);
                block.layoutXProperty().bind(x);

                overlay.getChildren().add(block);
            }
        }

        // draw due markers LAST so they appear above lines but below blocks if needed
        drawDueMarkers();
    }

    // RED MARKERS: uses your Event.getDueDate() and Event.getDueTime()
    private void drawDueMarkers() {
        if (events == null) return;

        Map<Integer, Map<Integer, Integer>> counts = new HashMap<>();

        for (Event e : events) {
            if (e == null) continue;

            LocalDate d = e.getDueDate();
            LocalTime t = e.getDueTime();

            if (d == null || t == null) continue;

            if (d.isBefore(weekStart) || d.isAfter(weekStart.plusDays(4))) continue;

            int dayIdx = (int) (d.toEpochDay() - weekStart.toEpochDay());
            if (dayIdx < 0 || dayIdx > 4) continue;

            int minute = t.getHour() * 60 + t.getMinute();
            if (minute < MINUTES_START) minute = MINUTES_START;
            if (minute > MINUTES_END) minute = MINUTES_END;

            counts.computeIfAbsent(dayIdx, k -> new HashMap<>());
            Map<Integer, Integer> map = counts.get(dayIdx);
            map.put(minute, map.getOrDefault(minute, 0) + 1);
        }

        for (var entry : counts.entrySet()) {
            int dayIdx = entry.getKey();
            Pane overlay = overlays[dayIdx];
            if (overlay == null) continue;

            for (var p : entry.getValue().entrySet()) {
                int minute = p.getKey();
                int count = p.getValue();

                double y = 8 + (minute - MINUTES_START) * PIX_PER_MIN;

                // thin line
                Region line = new Region();
                line.setStyle("-fx-background-color: rgba(255,59,48,0.92);");
                line.setMinHeight(2);
                line.setPrefHeight(2);
                line.setMaxHeight(2);
                line.setLayoutY(y);
                line.setLayoutX(24);
                line.prefWidthProperty().bind(overlay.widthProperty().subtract(48));

                // dot
                Circle dot = new Circle(5, Color.web("#FF3B30"));
                dot.setLayoutX(14);
                dot.setLayoutY(y + 1);

                // count
                Label lbl = new Label(String.valueOf(count));
                lbl.setStyle("-fx-text-fill: #FF3B30; -fx-font-weight: 900;");
                lbl.setLayoutY(y - 10);
                lbl.layoutXProperty().bind(overlay.widthProperty().subtract(22));

                overlay.getChildren().addAll(line, dot, lbl);
            }
        }
    }

    private Region classBlock(ClassItem cls, int colorIdx) {
        Color base = CLASS_COLORS[Math.floorMod(colorIdx, CLASS_COLORS.length)];

        BorderPane box = new BorderPane();
        box.setPadding(new Insets(10));
        box.setStyle(
                "-fx-background-color: " + rgba(base, 0.22) + ";" +
                        "-fx-background-radius: 16;" +
                        "-fx-border-radius: 16;" +
                        "-fx-border-color: rgba(60,60,67,0.18);" +
                        "-fx-border-width: 1;"
        );
        box.setEffect(new DropShadow(10, Color.rgb(0,0,0,0.10)));

        Label title = new Label(displayTitle(cls));
        title.setStyle("-fx-text-fill: " + TEXT_MAIN + "; -fx-font-weight: 900;");
        title.setMaxWidth(Double.MAX_VALUE);
        title.setTextOverrun(OverrunStyle.ELLIPSIS);

        Label time = new Label(formatTime(cls.startTime) + " – " + formatTime(cls.endTime));
        time.setStyle("-fx-text-fill: " + TEXT_SUB + "; -fx-font-weight: 700;");
        time.setMaxWidth(Double.MAX_VALUE);
        time.setTextOverrun(OverrunStyle.ELLIPSIS);

        VBox text = new VBox(4, title, time);
        text.setAlignment(Pos.TOP_LEFT);

        Button del = new Button("×");
        del.setStyle("-fx-background-color: transparent; -fx-text-fill: " + TEXT_MAIN + "; -fx-font-size: 14; -fx-font-weight: 900;");
        del.setOnAction(a -> deleteClass(cls));

        box.setCenter(text);
        box.setRight(del);
        BorderPane.setAlignment(del, Pos.TOP_RIGHT);

        // CLICK TO EDIT
        box.setOnMouseClicked(ev -> {
            if (ev.getTarget() instanceof Button) return;
            editClass(cls);
        });

        return box;
    }

    // --- overlap logic ---
    private static final class Occ {
        final ClassItem cls;
        final LocalTime start;
        final LocalTime end;
        int startMin, endMin;
        int colIndex = 0;
        int colCount = 1;

        Occ(ClassItem cls, LocalTime start, LocalTime end) {
            this.cls = cls;
            this.start = start;
            this.end = end;
        }
    }

    private void layoutOverlaps(List<Occ> occs) {
        for (Occ o : occs) {
            o.startMin = clampMinute(o.start);
            o.endMin = clampMinute(o.end);
            if (o.endMin <= o.startMin) o.endMin = Math.min(MINUTES_END, o.startMin + 30);
            o.colIndex = 0;
            o.colCount = 1;
        }

        occs.sort(Comparator.comparingInt((Occ o) -> o.startMin).thenComparingInt(o -> o.endMin));

        List<Occ> active = new ArrayList<>();
        PriorityQueue<Integer> free = new PriorityQueue<>();
        int nextCol = 0;

        for (Occ o : occs) {
            for (Iterator<Occ> it = active.iterator(); it.hasNext();) {
                Occ a = it.next();
                if (a.endMin <= o.startMin) {
                    free.add(a.colIndex);
                    it.remove();
                }
            }
            if (!free.isEmpty()) o.colIndex = free.poll();
            else o.colIndex = nextCol++;

            active.add(o);

            int maxCol = 0;
            for (Occ a : active) maxCol = Math.max(maxCol, a.colIndex);
            int cols = maxCol + 1;
            for (Occ a : active) a.colCount = Math.max(a.colCount, cols);
        }
    }

    // --- small helpers ---
    private int clampMinute(LocalTime t) {
        int m = t.getHour() * 60 + t.getMinute();
        if (m < MINUTES_START) m = MINUTES_START;
        if (m > MINUTES_END) m = MINUTES_END;
        return m;
    }

    private static int mon0(DayOfWeek d) {
        return d.getValue() - DayOfWeek.MONDAY.getValue();
    }

    private static String shortDow(DayOfWeek d) {
        return switch (d) {
            case MONDAY -> "MON";
            case TUESDAY -> "TUE";
            case WEDNESDAY -> "WED";
            case THURSDAY -> "THU";
            case FRIDAY -> "FRI";
            default -> d.toString();
        };
    }

    private static String formatHour(int hour24) {
        int h = hour24 % 12;
        if (h == 0) h = 12;
        String ap = (hour24 < 12) ? "AM" : "PM";
        return h + " " + ap;
    }

    private static String formatTime(LocalTime t) {
        if (t == null) return "";
        int h24 = t.getHour();
        int h = h24 % 12;
        if (h == 0) h = 12;
        String ap = (h24 < 12) ? "am" : "pm";
        String mm = String.format("%02d", t.getMinute());
        return h + ":" + mm + ap;
    }

    private static String rgba(Color c, double a) {
        int r = (int) Math.round(c.getRed() * 255);
        int g = (int) Math.round(c.getGreen() * 255);
        int b = (int) Math.round(c.getBlue() * 255);
        return "rgba(" + r + "," + g + "," + b + "," + a + ")";
    }

    private static String displayTitle(ClassItem c) {
        if (c == null) return "";

        // Prefer full/human title first
        if (c.CourseFullName != null && !c.CourseFullName.isBlank()) {
            return c.CourseFullName.trim();
        }

        // Next best: short label/name
        if (c.CourseName != null && !c.CourseName.isBlank()) {
            return c.CourseName.trim();
        }

        // Fallback: course code (e.g., MATH 3080)
        if (c.CourseCode != null && !c.CourseCode.isBlank()) {
            return c.CourseCode.trim();
        }

        // Last resort
        return "";
    }


    private static int stableColorIndex(ClassItem c) {
        if (c == null) return 0;
        return Objects.hash(c.CourseCode, c.CRN, c.CourseName);
    }
}
