import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class EventStore {
    private static final String DELIM = "!flag!";

    private final Path dir;
    private final Path file;

    public EventStore(String appFolderName, String filename) {
        this.dir = Path.of(System.getProperty("user.home"), appFolderName);
        this.file = dir.resolve(filename);
    }

    public List<Event> load() {
        List<Event> out = new ArrayList<>();
        try {
            if (!Files.exists(file)) return out;

            try (BufferedReader br = new BufferedReader(new FileReader(file.toFile()))) {
                String line;
                while ((line = br.readLine()) != null) {
                    String[] p = line.split(DELIM, -1);
                    if (p.length != 6) continue;

                    String topic = unescape(p[0]);
                    LocalDate date = LocalDate.parse(p[1]);
                    LocalTime time = LocalTime.parse(p[2]);
                    int priority = Integer.parseInt(p[3]);
                    EventType type = EventType.fromCode(Integer.parseInt(p[4]));
                    boolean completed = Boolean.parseBoolean(p[5]);

                    out.add(new Event(topic, type, date, time, priority, completed));
                }
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        return out;
    }

    public void save(List<Event> events) {
        try {
            Files.createDirectories(dir);

            try (BufferedWriter bw = new BufferedWriter(new FileWriter(file.toFile()))) {
                for (Event e : events) {
                    bw.write(escape(e.getTopic())); bw.write(DELIM);
                    bw.write(e.getDueDate().toString()); bw.write(DELIM);
                    bw.write(e.getDueTime().toString()); bw.write(DELIM);
                    bw.write(Integer.toString(e.getPriority())); bw.write(DELIM);
                    bw.write(Integer.toString(e.getType().code())); bw.write(DELIM);
                    bw.write(Boolean.toString(e.isCompleted()));
                    bw.newLine();
                }
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    private static String escape(String s) {
        return s.replace("\\", "\\\\").replace("\n", "\\n");
    }

    private static String unescape(String s) {
        return s.replace("\\n", "\n").replace("\\\\", "\\");
    }
}