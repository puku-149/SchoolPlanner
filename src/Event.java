import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;

public class Event implements Comparable<Event> {
    private final String topic;
    private final EventType type;
    private final LocalDate dueDate;
    private final LocalTime dueTime;
    private final int priority;
    private final BooleanProperty completed = new SimpleBooleanProperty(false);

    public Event(String topic, EventType type, LocalDate dueDate, LocalTime dueTime, int priority) {
        this(topic, type, dueDate, dueTime, priority, false);
    }

    public Event(String topic, EventType type, LocalDate dueDate, LocalTime dueTime, int priority, boolean completed) {
        this.topic = topic;
        this.type = type;
        this.dueDate = dueDate;
        this.dueTime = dueTime;
        this.priority = priority;
        this.completed.set(completed);
    }

    public String getTopic() { return topic; }
    public EventType getType() { return type; }
    public LocalDate getDueDate() { return dueDate; }
    public LocalTime getDueTime() { return dueTime; }
    public int getPriority() { return priority; }
    public boolean isCompleted() { return completed.get(); }
    public void setCompleted(boolean v) { completed.set(v); }
    public BooleanProperty completedProperty() { return completed; }
    public int dueMinuteOfDay() {
        return dueTime.getHour() * 60 + dueTime.getMinute();
    }


    @Override
    public int compareTo(Event other) {
        int c;

        c = this.dueDate.compareTo(other.dueDate);
        if (c != 0) return c;

        c = this.dueTime.compareTo(other.dueTime);
        if (c != 0) return c;

        c = Integer.compare(other.priority, this.priority);
        if (c != 0) return c;

        c = Integer.compare(other.type.code(), this.type.code());
        if (c != 0) return c;

        c = Boolean.compare(this.isCompleted(), other.isCompleted());
        if (c != 0) return c;

        return this.topic.compareToIgnoreCase(other.topic);
    }

    @Override
    public boolean equals(Object obj) {
        if (!(obj instanceof Event e)) return false;
        return Objects.equals(topic, e.topic) &&
                type == e.type &&
                Objects.equals(dueDate, e.dueDate) &&
                Objects.equals(dueTime, e.dueTime) &&
                priority == e.priority &&
                isCompleted() == e.isCompleted();
    }

    @Override
    public int hashCode() {
        return Objects.hash(topic, type, dueDate, dueTime, priority, isCompleted());
    }

    @Override
    public String toString() {
        return "Event{" +
                "topic='" + topic + '\'' +
                ", type=" + type +
                ", dueDate=" + dueDate +
                ", dueTime=" + dueTime +
                ", priority=" + priority +
                ", completed=" + isCompleted() +
                '}';
    }
}