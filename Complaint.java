package model;

import java.time.Duration;
import java.time.LocalDateTime;



/**
 * A complaint filed by a citizen. Fields mirror the `complaint` table;
 * a few extra fields (citizenName, deptName, teamName) are filled from JOINs
 * when displaying to the admin.
 */
public class Complaint {



    private double latitude;
    private double longitude;
    private LocalDateTime capturedAt;

    private int complaintId;
    private int citizenId;
    private String category;
    private String title;
    private String description;
    private String location;
    private String landmark;
    private int wardNo;
    private String imagePath;
    private Priority priority = Priority.MEDIUM;
    private Integer deptId;
    private Integer teamId;
    private Status status = Status.SUBMITTED;
    private LocalDateTime complaintDate;
    private LocalDateTime expectedResolution;
    private LocalDateTime actualResolution;
    private String remarks;

    // filled from joins (display only)
    private String citizenName;
    private String citizenEmail;
    private String deptName;
    private String teamName;

    public Complaint() { }

    public int getComplaintId() { return complaintId; }
    public void setComplaintId(int complaintId) { this.complaintId = complaintId; }

    public int getCitizenId() { return citizenId; }
    public void setCitizenId(int citizenId) { this.citizenId = citizenId; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getLandmark() { return landmark; }
    public void setLandmark(String landmark) { this.landmark = landmark; }

    public int getWardNo() { return wardNo; }
    public void setWardNo(int wardNo) { this.wardNo = wardNo; }

    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath)
    { this.imagePath = imagePath;
    }
    public double getLatitude() {
        return latitude;
    }

    public void setLatitude(double latitude) {
        this.latitude = latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public void setLongitude(double longitude) {
        this.longitude = longitude;
    }

    public LocalDateTime getCapturedAt() {
        return capturedAt;
    }

    public void setCapturedAt(LocalDateTime capturedAt) {
        this.capturedAt = capturedAt;
    }


    public Priority getPriority() { return priority; }
    public void setPriority(Priority priority) { this.priority = priority; }

    public Integer getDeptId() { return deptId; }
    public void setDeptId(Integer deptId) { this.deptId = deptId; }

    public Integer getTeamId() { return teamId; }
    public void setTeamId(Integer teamId) { this.teamId = teamId; }

    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }

    public LocalDateTime getComplaintDate() { return complaintDate; }
    public void setComplaintDate(LocalDateTime complaintDate) { this.complaintDate = complaintDate; }

    public LocalDateTime getExpectedResolution() { return expectedResolution; }
    public void setExpectedResolution(LocalDateTime expectedResolution) { this.expectedResolution = expectedResolution; }

    public LocalDateTime getActualResolution() { return actualResolution; }
    public void setActualResolution(LocalDateTime actualResolution) { this.actualResolution = actualResolution; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }

    public String getCitizenName() { return citizenName; }
    public void setCitizenName(String citizenName) { this.citizenName = citizenName; }

    public String getCitizenEmail() { return citizenEmail; }
    public void setCitizenEmail(String citizenEmail) { this.citizenEmail = citizenEmail; }

    public String getDeptName() { return deptName; }
    public void setDeptName(String deptName) { this.deptName = deptName; }

    public String getTeamName() { return teamName; }
    public void setTeamName(String teamName) { this.teamName = teamName; }

    /**
     * Human-readable time left until the deadline (based on Date-Time API).
     * Returns "Resolved" / "Overdue" where appropriate.
     */
    public String remainingTime() {
        if (status == Status.RESOLVED || status == Status.CLOSED) return "Resolved";
        if (expectedResolution == null) return "-";
        Duration d = Duration.between(LocalDateTime.now(), expectedResolution);
        if (d.isNegative() || d.isZero()) return "OVERDUE";
        long hours = d.toHours();
        long minutes = d.toMinutes() % 60;
        return hours + "h " + minutes + "m left";
    }

    /** True when the deadline has passed and the complaint is not finished. */
    public boolean isOverdue() {
        if (expectedResolution == null) return false;
        if (status == Status.RESOLVED || status == Status.CLOSED || status == Status.REJECTED) return false;
        return LocalDateTime.now().isAfter(expectedResolution);
    }
}
