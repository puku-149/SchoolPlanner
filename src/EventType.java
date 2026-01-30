public enum EventType {
    MISC(0, "Misc"),
    ASSIGNMENT(1, "Assignment"),
    QUIZ(2, "Quiz"),
    TEST(3, "Test");

    private final int code;
    private final String label;

    EventType(int code, String label) {
        this.code = code;
        this.label = label;
    }

    public int code() { return code; }

    @Override
    public String toString() { return label; }

    public static EventType fromCode(int code) {
        for (EventType t : values()) if (t.code == code) return t;
        return MISC;
    }
}