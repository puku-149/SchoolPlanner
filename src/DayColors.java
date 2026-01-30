import javafx.scene.paint.Color;
import java.time.DayOfWeek;

public final class DayColors {
    private DayColors() {}

    // iOS-ish palette for Sun..Sat (7 colors)
    public static final Color SUN = Color.web("#FFD60A");
    public static final Color MON = Color.web("#007AFF");
    public static final Color TUE = Color.web("#34C759");
    public static final Color WED = Color.web("#FF9500");
    public static final Color THU = Color.web("#AF52DE");
    public static final Color FRI = Color.web("#FF2D55");
    public static final Color SAT = Color.web("#5AC8FA");

    public static Color color(DayOfWeek d) {
        return switch (d) {
            case SUNDAY -> SUN;
            case MONDAY -> MON;
            case TUESDAY -> TUE;
            case WEDNESDAY -> WED;
            case THURSDAY -> THU;
            case FRIDAY -> FRI;
            case SATURDAY -> SAT;
        };
    }

    public static String rgba(Color c, double a) {
        int r = (int)Math.round(c.getRed() * 255);
        int g = (int)Math.round(c.getGreen() * 255);
        int b = (int)Math.round(c.getBlue() * 255);
        return "rgba(" + r + "," + g + "," + b + "," + a + ")";
    }
}
