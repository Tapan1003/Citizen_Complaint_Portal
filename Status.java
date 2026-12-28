package model;

/**
 * Life-cycle states of a complaint. Stored in the DB as the enum name.
 */
public enum Status {
    SUBMITTED,
    UNDER_REVIEW,
    ASSIGNED,
    ACCEPTED,
    IN_PROGRESS,
    WAITING_FOR_CITIZEN,
    RESOLVED,
    CLOSED,
    REJECTED,
    REOPENED;

    /** A complaint can be edited/deleted by the citizen only while still SUBMITTED. */
    public boolean isEditableByCitizen() { return this == SUBMITTED; }

    /** Feedback is allowed only after the work is finished. */
    public boolean allowsFeedback() { return this == RESOLVED || this == CLOSED; }

    /** Safe parse from a DB string; defaults to SUBMITTED. Use for values already in the DB. */
    public static Status from(String s) {
        try { return Status.valueOf(s.trim().toUpperCase()); }
        catch (Exception e) { return SUBMITTED; }
    }

    /** Strict parse for user input: returns null if the text is not a valid status. */
    public static Status parse(String s) {
        if (s == null) return null;
        try { return Status.valueOf(s.trim().toUpperCase()); }
        catch (Exception e) { return null; }
    }
}
