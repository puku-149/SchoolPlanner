import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.EnumSet;

public class Class {
    String CourseName;
    int CRN;
    String CourseCode;
    //String CourseFullName;

    EnumSet<DayOfWeek> days;
    LocalTime startTime;
    LocalTime endTime;

    public Class(String CN, int crn, String CC) {
        CourseName = CN;
        CRN = crn;
        CourseCode = CC;
        days = EnumSet.noneOf(DayOfWeek.class);
        startTime = null;
        endTime = null;
    }

    public Class(String CN, int crn, String CC, EnumSet<DayOfWeek> d, LocalTime start, LocalTime end) {
        this(CN, crn, CC);
        days = (d == null) ? EnumSet.noneOf(DayOfWeek.class) : EnumSet.copyOf(d);
        startTime = start;
        endTime = end;
    }

    public Class(String CN, int crn, String CC, String CFN, EnumSet<DayOfWeek> d, LocalTime start, LocalTime end) {
        this(CN, crn, CC);
        days = (d == null) ? EnumSet.noneOf(DayOfWeek.class) : EnumSet.copyOf(d);
        startTime = start;
        endTime = end;
    }
}
