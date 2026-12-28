package model;

/**
 * Complaint priority. Ordinal order (LOW..EMERGENCY) doubles as severity:
 * a higher ordinal = more severe = processed first.
 * Each level also carries its resolution deadline in hours.
 *
 * Syllabus link: enums / OOP; deadline used with Date-Time API.
 */
public enum Priority {
    LOW(7 * 24),        // 7 days
    MEDIUM(3 * 24),     // 3 days
    HIGH(24),           // 24 hours
    EMERGENCY(6);       // 6 hours

    private final int deadlineHours;

    Priority(int deadlineHours) { this.deadlineHours = deadlineHours; }

    public int getDeadlineHours() { return deadlineHours; }

    /** Higher = more severe (EMERGENCY is highest). */
    public int severity() { return ordinal(); }

    /** Safe parse from a DB string; defaults to MEDIUM. Use for values already in the DB. */
    public static Priority from(String s) {
        try { return Priority.valueOf(s.trim().toUpperCase()); }
        catch (Exception e) { return MEDIUM; }
    }

    /** Strict parse for user input: returns null if the text is not a valid priority. */
    public static Priority parse(String s) {
        if (s == null) return null;
        try { return Priority.valueOf(s.trim().toUpperCase()); }
        catch (Exception e) { return null; }
    }
}
