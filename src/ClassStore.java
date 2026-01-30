// ClassStore.java
import java.io.*;
import java.nio.file.*;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

public class ClassStore {
    private final Path path;

    public ClassStore(String folderName, String fileName) {
        Path dir = Paths.get(System.getProperty("user.home"), folderName);
        try { Files.createDirectories(dir); } catch (Exception ignored) {}
        this.path = dir.resolve(fileName);
    }

    public List<ClassItem> load() {
        List<ClassItem> out = new ArrayList<>();
        if (!Files.exists(path)) return out;

        try (BufferedReader br = Files.newBufferedReader(path)) {
            String line;
            while ((line = br.readLine()) != null) {
                // Format:
                // CourseName|CRN|CourseCode|CourseFullName|online|daysCsv|start|end|notesEscaped
                String[] p = line.split("\\|", -1);
                if (p.length < 9) continue;

                String courseName = unesc(p[0]);
                int crn = parseIntSafe(p[1], 0);
                String courseCode = unesc(p[2]);
                String fullName = unesc(p[3]);
                boolean online = Boolean.parseBoolean(p[4]);

                EnumSet<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
                String daysCsv = p[5].trim();
                if (!daysCsv.isBlank()) {
                    String[] ds = daysCsv.split(",");
                    for (String s : ds) {
                        DayOfWeek d = parseDay(s.trim());
                        if (d != null) days.add(d);
                    }
                }

                LocalTime start = parseTime(p[6]);
                LocalTime end = parseTime(p[7]);

                String notes = unesc(p[8]);

                ClassItem c = new ClassItem(courseName, crn, courseCode);
                c.CourseFullName = fullName.isBlank() ? null : fullName;
                c.online = online;
                c.days = days;
                c.startTime = start;
                c.endTime = end;
                c.details = notes == null ? "" : notes;

                out.add(c);
            }
        } catch (Exception ignored) {}

        return out;
    }

    public void save(List<ClassItem> classes) {
        try (BufferedWriter bw = Files.newBufferedWriter(path)) {
            for (ClassItem c : classes) {
                String days = "";
                if (c.days != null && !c.days.isEmpty()) {
                    StringBuilder sb = new StringBuilder();
                    for (DayOfWeek d : c.days) {
                        if (!sb.isEmpty()) sb.append(",");
                        sb.append(d.name());
                    }
                    days = sb.toString();
                }

                String start = (c.startTime == null) ? "" : c.startTime.toString();
                String end = (c.endTime == null) ? "" : c.endTime.toString();

                String line = String.join("|",
                        esc(nz(c.CourseName)),
                        Integer.toString(c.CRN),
                        esc(nz(c.CourseCode)),
                        esc(nz(c.CourseFullName)),
                        Boolean.toString(c.online),
                        days,
                        start,
                        end,
                        esc(nz(c.details))
                );
                bw.write(line);
                bw.newLine();
            }
        } catch (Exception ignored) {}
    }

    private static String nz(String s) { return s == null ? "" : s; }

    private static int parseIntSafe(String s, int def) {
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return def; }
    }

    private static LocalTime parseTime(String s) {
        try {
            if (s == null || s.isBlank()) return null;
            return LocalTime.parse(s.trim());
        } catch (Exception e) {
            return null;
        }
    }

    private static DayOfWeek parseDay(String s) {
        try {
            if (s == null || s.isBlank()) return null;
            return DayOfWeek.valueOf(s.trim().toUpperCase());
        } catch (Exception e) {
            return null;
        }
    }

    // Escape pipes and newlines so we can store notes safely in one line.
    private static String esc(String s) {
        return nz(s)
                .replace("\\", "\\\\")
                .replace("|", "\\p")
                .replace("\n", "\\n")
                .replace("\r", "");
    }

    private static String unesc(String s) {
        if (s == null) return "";
        String out = s;
        out = out.replace("\\n", "\n");
        out = out.replace("\\p", "|");
        out = out.replace("\\\\", "\\");
        return out;
    }
}
