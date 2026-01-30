// ClassItem.java
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.Objects;

public class ClassItem {
    public String CourseName;       // short label (e.g., MATH)
    public int CRN;
    public String CourseCode;       // display code (e.g., MATH 2040)
    public String CourseFullName;   // optional full title

    public boolean online = false;

    public EnumSet<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
    public LocalTime startTime;
    public LocalTime endTime;

    public String details = "";       // NEW: Additional Details

    public ClassItem(String courseName, int crn, String courseCode) {
        this.CourseName = courseName;
        this.CRN = crn;
        this.CourseCode = courseCode;
    }

    public ClassItem(String courseName, int crn, String courseCode, String fullName) {
        this(courseName, crn, courseCode);
        this.CourseFullName = fullName;
    }

    public boolean isOnline() {
        // Keep explicit online behavior; days/time missing should NOT silently become "online".
        return online;
    }

    public String displayTitle() {
        if (CourseCode != null && !CourseCode.isBlank()) return CourseCode;
        if (CourseName != null && !CourseName.isBlank()) return CourseName;
        return "Class";
    }

    @Override
    public String toString() {
        if (isOnline()) return displayTitle() + " (Online)";
        String d = (days == null || days.isEmpty()) ? "No days" : days.toString();
        String t = (startTime == null || endTime == null) ? "" : (startTime + " - " + endTime);
        return displayTitle() + " • " + d + (t.isBlank() ? "" : (" • " + t));
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof ClassItem c)) return false;
        return CRN == c.CRN
                && Objects.equals(CourseName, c.CourseName)
                && Objects.equals(CourseCode, c.CourseCode)
                && Objects.equals(CourseFullName, c.CourseFullName)
                && Objects.equals(days, c.days)
                && Objects.equals(startTime, c.startTime)
                && Objects.equals(endTime, c.endTime)
                && online == c.online
                && Objects.equals(details, c.details);
    }

    @Override
    public int hashCode() {
        return Objects.hash(CourseName, CRN, CourseCode, CourseFullName, online, days, startTime, endTime, details);
    }
}
