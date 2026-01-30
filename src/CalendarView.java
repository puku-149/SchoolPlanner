// CalendarView.java
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.Map;

public class CalendarView extends BorderPane {

    private static final String TEXT_MAIN = "#1C1C1E";

    // 7 colors for Sun..Sat
    private static final Color[] DAY_COLORS = new Color[] {
            Color.web("#FF3B30"), // Sun
            Color.web("#FF9500"), // Mon
            Color.web("#FFCC00"), // Tue
            Color.web("#34C759"), // Wed
            Color.web("#0A84FF"), // Thu
            Color.web("#5856D6"), // Fri
            Color.web("#AF52DE")  // Sat
    };

    private YearMonth month = YearMonth.now();

    private ObservableList<Event> allEvents;
    private ObservableList<Event> visibleEvents;

    private final GridPane grid = new GridPane();

    public CalendarView() {
        setPadding(new Insets(12));
        setStyle("-fx-background-color: #F2F2F7;");

        grid.setHgap(10);
        grid.setVgap(10);
        grid.setMinSize(0, 0);

        setCenter(grid);
        rebuild();
    }

    public void bind(ObservableList<Event> all, ObservableList<Event> visible) {
        this.allEvents = all;
        this.visibleEvents = visible;

        if (allEvents != null) allEvents.addListener((ListChangeListener<Event>) c -> rebuild());
        if (visibleEvents != null) visibleEvents.addListener((ListChangeListener<Event>) c -> rebuild());

        rebuild();
    }

    public void setMonth(YearMonth m) {
        if (m == null) return;
        this.month = m;
        rebuild();
    }

    public YearMonth getMonth() {
        return month;
    }

    private void rebuild() {
        grid.getChildren().clear();
        grid.getColumnConstraints().clear();
        grid.getRowConstraints().clear();

        for (int i = 0; i < 7; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setHgrow(Priority.ALWAYS);
            cc.setMinWidth(0);
            grid.getColumnConstraints().add(cc);
        }

        RowConstraints headerRow = new RowConstraints();
        headerRow.setMinHeight(38);
        headerRow.setVgrow(Priority.NEVER);
        grid.getRowConstraints().add(headerRow);

        for (int r = 0; r < 6; r++) {
            RowConstraints rc = new RowConstraints();
            rc.setVgrow(Priority.ALWAYS);
            rc.setMinHeight(0);
            grid.getRowConstraints().add(rc);
        }

        DayOfWeek[] dows = new DayOfWeek[] {
                DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY
        };

        // Header row
        for (int c = 0; c < 7; c++) {
            Label h = new Label(shortDow(dows[c]));
            h.setStyle("-fx-text-fill: " + TEXT_MAIN + "; -fx-font-weight: 900;");

            StackPane head = new StackPane(h);
            head.setPadding(new Insets(8));
            head.setStyle(
                    "-fx-background-radius: 14;" +
                            "-fx-border-color: rgba(60,60,67,0.12);" +
                            "-fx-border-radius: 14;"
            );

            // Keep header subtle but visible
            head.setBackground(new Background(new BackgroundFill(
                    Color.web(rgba(dayColor(dows[c]), 0.18)),
                    new CornerRadii(14),
                    Insets.EMPTY
            )));

            grid.add(head, c, 0);
        }

        Map<LocalDate, Integer> counts = buildCounts();

        LocalDate firstOfMonth = month.atDay(1);
        int firstDowIndex = dowIndexSun0(firstOfMonth.getDayOfWeek());
        LocalDate start = firstOfMonth.minusDays(firstDowIndex);

        for (int cell = 0; cell < 42; cell++) {
            LocalDate date = start.plusDays(cell);

            int row = (cell / 7) + 1;
            int col = (cell % 7);

            boolean inMonth = date.getMonth() == month.getMonth();

            StackPane dayCell = buildDayCell(date, inMonth, counts.getOrDefault(date, 0));
            grid.add(dayCell, col, row);
        }
    }

    private StackPane buildDayCell(LocalDate date, boolean inMonth, int count) {
        DayOfWeek dow = date.getDayOfWeek();
        Color tint = dayColor(dow);

        Label num = new Label(String.valueOf(date.getDayOfMonth()));
        num.setStyle("-fx-text-fill: " + TEXT_MAIN + "; -fx-font-weight: 900; -fx-font-size: 14;");

        VBox content = new VBox(8);
        content.setPadding(new Insets(10));
        content.setAlignment(Pos.TOP_LEFT);

        content.getChildren().add(num);

        if (count > 0) {
            Circle dot = new Circle(4, tint);
            Label cnt = new Label(String.valueOf(count));
            cnt.setStyle("-fx-text-fill: " + TEXT_MAIN + "; -fx-font-weight: 900;");

            HBox badge = new HBox(6, dot, cnt);
            badge.setAlignment(Pos.CENTER_LEFT);
            content.getChildren().add(badge);
        }

        StackPane cell = new StackPane(content);
        cell.setAlignment(Pos.TOP_LEFT);

        // FIX: put the background color in the inline style so CSS can't override it
        double bgA = inMonth ? 0.42 : 0.18;     // strong
        double borderA = inMonth ? 0.22 : 0.14;

        String bg = rgba(tint, bgA);

        cell.setStyle(
                "-fx-background-color: " + bg + ";" +
                        "-fx-background-radius: 18;" +
                        "-fx-border-radius: 18;" +
                        "-fx-border-color: rgba(60,60,67," + borderA + ");" +
                        "-fx-border-width: 1;"
        );

        if (!inMonth) {
            num.setStyle("-fx-text-fill: rgba(28,28,30,0.45); -fx-font-weight: 900; -fx-font-size: 14;");
        }

        return cell;
    }

    private Map<LocalDate, Integer> buildCounts() {
        Map<LocalDate, Integer> counts = new HashMap<>();
        if (visibleEvents == null) return counts;

        for (Event e : visibleEvents) {
            LocalDate d = e.getDueDate();
            if (d == null) continue;
            counts.put(d, counts.getOrDefault(d, 0) + 1);
        }
        return counts;
    }

    private static int dowIndexSun0(DayOfWeek d) {
        return switch (d) {
            case SUNDAY -> 0;
            case MONDAY -> 1;
            case TUESDAY -> 2;
            case WEDNESDAY -> 3;
            case THURSDAY -> 4;
            case FRIDAY -> 5;
            case SATURDAY -> 6;
        };
    }

    private static String shortDow(DayOfWeek d) {
        return switch (d) {
            case MONDAY -> "Sun".equals("") ? "Mon" : "Mon"; // keep trivial stable
            case TUESDAY -> "Tue";
            case WEDNESDAY -> "Wed";
            case THURSDAY -> "Thu";
            case FRIDAY -> "Fri";
            case SATURDAY -> "Sat";
            case SUNDAY -> "Sun";
        };
    }

    private static Color dayColor(DayOfWeek d) {
        int idx = dowIndexSun0(d);
        return DAY_COLORS[idx];
    }

    private static String rgba(Color c, double a) {
        int r = (int) Math.round(c.getRed() * 255);
        int g = (int) Math.round(c.getGreen() * 255);
        int b = (int) Math.round(c.getBlue() * 255);
        return "rgba(" + r + "," + g + "," + b + "," + a + ")";
    }
}
