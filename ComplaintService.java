package service;

import db.DBConnection;
import complaintds.MyHashMap;
import complaintds.MyLinkedList;
import complaintds.MyPriorityQueue;
import complaintds.MyQueue;
import model.Complaint;
import model.Priority;
import model.Status;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;


public class ComplaintService {

    /** Available complaint categories (shown in the citizen menu). */
    public static final String[] CATEGORIES = {
            "Road Damage", "Water Supply", "Electricity", "Garbage Collection",
            "Drainage/Sewage", "Public Transport",
            "Illegal Construction", "Animal Control"
    };
    /** In-memory cache demonstrating custom hashing (id -> Complaint). */
    private final MyHashMap<Integer, Complaint> cache = new MyHashMap<>();

    private static final String BASE_SELECT =
            "SELECT c.complaint_id, c.citizen_id, c.category, c.title, c.description, " +
                    "c.latitude, c.longitude, c.captured_at, c.image_path, " +
                    "c.priority, c.dept_id, c.team_id, c.status, " +
                    "c.complaint_date, c.expected_resolution, c.actual_resolution, c.remarks, " +
                    "CONCAT(ci.first_name,' ',ci.last_name) AS citizen_name, ci.email AS citizen_email, " +
                    "d.name AS dept_name, t.name AS team_name " +
                    "FROM complaint c " +
                    "JOIN citizen ci ON c.citizen_id = ci.citizen_id " +
                    "LEFT JOIN department d ON c.dept_id = d.dept_id " +
                    "LEFT JOIN team t ON c.team_id = t.team_id ";


    private static final java.util.Map<String, String> CATEGORY_DEPARTMENT = new java.util.LinkedHashMap<>();
    static {
        CATEGORY_DEPARTMENT.put("Road Damage",          "Road Department");
        CATEGORY_DEPARTMENT.put("Water Supply",          "Water Department");
        CATEGORY_DEPARTMENT.put("Electricity",           "Electricity Department");
        CATEGORY_DEPARTMENT.put("Garbage Collection",    "Sanitation Department");
        CATEGORY_DEPARTMENT.put("Drainage/Sewage",       "Drainage Department");
        CATEGORY_DEPARTMENT.put("Public Transport",      "Transport Department");
        CATEGORY_DEPARTMENT.put("Illegal Construction",  "Municipal Department");
        CATEGORY_DEPARTMENT.put("Animal Control",        "Municipal Department");
    }

    /** The single department responsible for a given complaint category (null if unmapped). */
    public String departmentForCategory(String category) {
        return CATEGORY_DEPARTMENT.get(category);
    }

    /** Auto-assign an initial priority based on the category. */
    public Priority autoPriority(String category) {
        switch (category) {
            case "Electricity":
            case "Water Supply":
            case "Drainage/Sewage":
            case "Traffic Signal":
                return Priority.HIGH;
            default:
                return Priority.MEDIUM;
        }
    }

    private Complaint mapRow(ResultSet rs) throws SQLException {
        Complaint c = new Complaint();
        c.setComplaintId(rs.getInt("complaint_id"));
        c.setCitizenId(rs.getInt("citizen_id"));
        c.setCategory(rs.getString("category"));
        c.setTitle(rs.getString("title"));
        c.setDescription(rs.getString("description"));
        c.setLatitude(rs.getDouble("latitude"));
        c.setLongitude(rs.getDouble("longitude"));

        Timestamp captured = rs.getTimestamp("captured_at");
        if(captured != null)
            c.setCapturedAt(captured.toLocalDateTime());

        c.setImagePath(rs.getString("image_path"));
        c.setPriority(Priority.from(rs.getString("priority")));
        int dept = rs.getInt("dept_id"); c.setDeptId(rs.wasNull() ? null : dept);
        int team = rs.getInt("team_id"); c.setTeamId(rs.wasNull() ? null : team);
        c.setStatus(Status.from(rs.getString("status")));
        Timestamp cd = rs.getTimestamp("complaint_date");
        if (cd != null) c.setComplaintDate(cd.toLocalDateTime());
        Timestamp er = rs.getTimestamp("expected_resolution");
        if (er != null) c.setExpectedResolution(er.toLocalDateTime());
        Timestamp ar = rs.getTimestamp("actual_resolution");
        if (ar != null) c.setActualResolution(ar.toLocalDateTime());
        c.setRemarks(rs.getString("remarks"));
        c.setCitizenName(rs.getString("citizen_name"));
        c.setCitizenEmail(rs.getString("citizen_email"));
        c.setDeptName(rs.getString("dept_name"));
        c.setTeamName(rs.getString("team_name"));
        return c;
    }


    /** Insert a new complaint; automatically assigns dept_id based on category, sets date, priority-based deadline, status=SUBMITTED. */
    public int submitComplaint(Complaint c) {
        LocalDateTime now = LocalDateTime.now();
        c.setComplaintDate(now);
        c.setExpectedResolution(now.plusHours(c.getPriority().getDeadlineHours()));
        c.setStatus(Status.SUBMITTED);

        // Automatically lookup dept_id from department table based on CATEGORY_DEPARTMENT mapping
        String deptName = departmentForCategory(c.getCategory());
        Integer deptId = getDeptIdByName(deptName);
        c.setDeptId(deptId);

        String sql = "INSERT INTO complaint " +
                "(citizen_id, category, title, description, latitude, longitude, captured_at, image_path, priority, dept_id, status, complaint_date, expected_resolution) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, c.getCitizenId());
            ps.setString(2, c.getCategory());
            ps.setString(3, c.getTitle());
            ps.setString(4, c.getDescription());

            ps.setDouble(5, c.getLatitude());
            ps.setDouble(6, c.getLongitude());

            if (c.getCapturedAt() == null)
                ps.setNull(7, Types.TIMESTAMP);
            else
                ps.setTimestamp(7, Timestamp.valueOf(c.getCapturedAt()));

            ps.setString(8, c.getImagePath());

            ps.setString(9, c.getPriority().name());

            if (deptId == null)
                ps.setNull(10, Types.INTEGER);
            else
                ps.setInt(10, deptId);

            ps.setString(11, c.getStatus().name());

            ps.setTimestamp(12, Timestamp.valueOf(c.getComplaintDate()));

            ps.setTimestamp(13, Timestamp.valueOf(c.getExpectedResolution()));


            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    c.setComplaintId(id);
                    addHistory(id, null, Status.SUBMITTED, "Complaint submitted (Auto-assigned to " + deptName + ")");
                    return id;
                }
            }
        } catch (SQLException e) {
            System.out.println("  ! Could not submit complaint: " + e.getMessage());
        }
        return -1;
    }
    /**
     * Admin assigns ONLY a team to the complaint.
     * The department remains automatically fixed based on the category.
     */
    public boolean assignDeptTeam(int id, int deptId, int teamId) {
        // Automatically fetch the assigned dept_id from the existing complaint to prevent override
        Complaint c = getComplaintById(id);
        if (c == null) {
            System.out.println("  ! Complaint not found.");
            return false;
        }

        // Use the complaint's automatically assigned dept_id instead of manual input
        Integer autoDeptId = c.getDeptId();

        String sql = "UPDATE complaint SET dept_id=?, team_id=?, status='ASSIGNED' WHERE complaint_id=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            if (autoDeptId == null) ps.setNull(1, Types.INTEGER);
            else ps.setInt(1, autoDeptId);

            ps.setInt(2, teamId);
            ps.setInt(3, id);

            boolean ok = ps.executeUpdate() > 0;
            if (ok) {
                addHistory(id, c.getStatus(), Status.ASSIGNED, "Assigned to team #" + teamId);
                cache.remove(id);
            }
            return ok;
        } catch (SQLException e) {
            System.out.println("  ! Assign failed: " + e.getMessage());
            return false;
        }
    }
    /** Helper method to get database dept_id by department name */
    public Integer getDeptIdByName(String deptName) {
        if (deptName == null) return null;
        String sql = "SELECT dept_id FROM department WHERE name = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, deptName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt("dept_id");
            }
        } catch (SQLException e) {
            System.out.println("  ! Department ID lookup failed: " + e.getMessage());
        }
        return null;
    }

    /** Edit title/description/location (only while SUBMITTED — enforced by caller). */
    public boolean editComplaint(
            int id,
            String title,
            String desc,
            double latitude,
            double longitude,
            LocalDateTime capturedAt) {
        String sql = "UPDATE complaint " +
                "SET title=?, description=?, latitude=?, longitude=?, captured_at=? " +
                "WHERE complaint_id=? AND status='SUBMITTED'";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, title);
            ps.setString(2, desc);
            ps.setDouble(3, latitude);
            ps.setDouble(4, longitude);
            if(capturedAt == null)
                ps.setNull(5, Types.TIMESTAMP);
            else
                ps.setTimestamp(5, Timestamp.valueOf(capturedAt));
            ps.setInt(6, id);
            boolean ok = ps.executeUpdate() > 0;
            if (ok) cache.remove(id);
            return ok;
        } catch (SQLException e) {
            System.out.println("  ! Edit failed: " + e.getMessage());
            return false;
        }
    }

    /** Delete a complaint that still belongs to the citizen and is SUBMITTED. */
    public boolean deleteComplaint(int id, int citizenId) {
        // history/inquiry rows reference the complaint; remove them first (FK safety).
        // A SUBMITTED complaint can already have inquiry messages (sendMessage has no
        // status restriction), so those must be cleaned up too or the DELETE below
        // fails on the FK constraint and looks like "not yours / not SUBMITTED".
        try (Connection con = DBConnection.getConnection()) {
            try (PreparedStatement h = con.prepareStatement(
                    "DELETE FROM complaint_history WHERE complaint_id=?")) {
                h.setInt(1, id);
                h.executeUpdate();
            }
            try (PreparedStatement i = con.prepareStatement(
                    "DELETE FROM inquiry WHERE complaint_id=?")) {
                i.setInt(1, id);
                i.executeUpdate();
            }
            try (PreparedStatement ps = con.prepareStatement(
                    "DELETE FROM complaint WHERE complaint_id=? AND citizen_id=? AND status='SUBMITTED'")) {
                ps.setInt(1, id);
                ps.setInt(2, citizenId);
                boolean ok = ps.executeUpdate() > 0;
                if (ok) cache.remove(id);
                return ok;
            }
        } catch (SQLException e) {
            System.out.println("  ! Delete failed: " + e.getMessage());
            return false;
        }
    }

    // ---------------------------------------------------------------
    // Read
    // ---------------------------------------------------------------

    /** Fast lookup by id using the custom hash-map cache first, then the DB. */
    public Complaint getComplaintById(int id) {
        if (cache.containsKey(id)) return cache.get(id);
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(BASE_SELECT + " WHERE c.complaint_id=?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Complaint c = mapRow(rs);
                    cache.put(id, c);
                    return c;
                }
            }
        } catch (SQLException e) {
            System.out.println("  ! Lookup failed: " + e.getMessage());
        }
        return null;
    }

    /** All complaints of one citizen, returned in a custom singly linked list. */
    public MyLinkedList<Complaint> getComplaintsByCitizen(int citizenId) {
        MyLinkedList<Complaint> list = new MyLinkedList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     BASE_SELECT + " WHERE c.citizen_id=? ORDER BY c.complaint_date DESC")) {
            ps.setInt(1, citizenId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            System.out.println("  ! Could not load complaints: " + e.getMessage());
        }
        return list;
    }

    /** Every complaint (admin view). */
    public List<Complaint> getAllComplaints() {
        List<Complaint> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(BASE_SELECT + " ORDER BY c.complaint_id")) {
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) {
            System.out.println("  ! Could not load complaints: " + e.getMessage());
        }
        return list;
    }

    /** Search across id / category / status / priority / citizen email or name. */
    public List<Complaint> search(String field, String value) {
        String where;
        switch (field) {
            case "id":       where = " WHERE c.complaint_id = ?"; break;
            case "category": where = " WHERE c.category = ?"; break;
            case "status":   where = " WHERE c.status = ?"; break;
            case "priority": where = " WHERE c.priority = ?"; break;
            case "email":    where = " WHERE ci.email = ?"; break;
            case "name":     where = " WHERE CONCAT(ci.first_name,' ',ci.last_name) LIKE ?"; break;
            default:         where = " WHERE c.category = ?";
        }
        List<Complaint> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(BASE_SELECT + where)) {
            if (field.equals("id")) ps.setInt(1, Integer.parseInt(value.trim()));
            else if (field.equals("name")) ps.setString(1, "%" + value + "%");
            else ps.setString(1, value);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (Exception e) {
            System.out.println("  ! Search failed: " + e.getMessage());
        }
        return list;
    }

    /** Filter by a single column (priority / status / dept name / category). */
    public List<Complaint> filter(String field, String value) {
        // reuse search where the columns match; dept handled specially
        if (field.equals("dept")) {
            List<Complaint> list = new ArrayList<>();
            try (Connection con = DBConnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(BASE_SELECT + " WHERE d.name = ?")) {
                ps.setString(1, value);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) list.add(mapRow(rs));
                }
            } catch (SQLException e) {
                System.out.println("  ! Filter failed: " + e.getMessage());
            }
            return list;
        }
        return search(field, value);
    }

    /** Sort a list in memory by the chosen key. */
    public void sort(List<Complaint> list, String key) {
        Comparator<Complaint> cmp;
        switch (key) {
            case "priority":
                cmp = (a, b) -> Integer.compare(b.getPriority().severity(), a.getPriority().severity());
                break;
            case "date":
                cmp = Comparator.comparing(Complaint::getComplaintDate);
                break;
            case "status":
                cmp = Comparator.comparing(c -> c.getStatus().name());
                break;
            case "name":
                cmp = Comparator.comparing(Complaint::getCitizenName);
                break;
            default:
                cmp = Comparator.comparingInt(Complaint::getComplaintId);
        }
        list.sort(cmp);
    }

    // ---------------------------------------------------------------
    // Priority queue processing  (DS: MyPriorityQueue + MyQueue)
    // ---------------------------------------------------------------

    /**
     * Build a priority queue of all "active" complaints (not resolved/closed/rejected)
     * and return them polled into a FIFO queue in true servicing order.
     */
    public MyQueue<Complaint> buildServicingOrder() {
        // ordering: higher severity first; on a tie, earlier complaint first
        Comparator<Complaint> order = (a, b) -> {
            int bySeverity = Integer.compare(a.getPriority().severity(), b.getPriority().severity());
            if (bySeverity != 0) return bySeverity;                        // max-heap wants greater first
            return Integer.compare(b.getComplaintId(), a.getComplaintId()); // smaller id => "greater"
        };
        MyPriorityQueue<Complaint> pq = new MyPriorityQueue<>(order);

        for (Complaint c : getAllComplaints()) {
            Status s = c.getStatus();
            if (s != Status.RESOLVED && s != Status.CLOSED && s != Status.REJECTED) {
                pq.add(c);
            }
        }
        MyQueue<Complaint> servicing = new MyQueue<>();
        while (!pq.isEmpty()) servicing.enqueue(pq.poll());
        return servicing;
    }

    // ---------------------------------------------------------------
    // Admin mutations
    // ---------------------------------------------------------------

    public boolean updatePriority(int id, Priority p) {
        boolean ok = simpleUpdate("UPDATE complaint SET priority=? WHERE complaint_id=?", p.name(), id);
        if (ok) cache.remove(id);
        return ok;
    }

    public boolean updateStatus(int id, Status oldStatus, Status newStatus) {
        boolean ok = simpleUpdate("UPDATE complaint SET status=? WHERE complaint_id=?", newStatus.name(), id);
        if (ok) { addHistory(id, oldStatus, newStatus, "Status updated"); cache.remove(id); }
        return ok;
    }

    /**
     * Resolve a complaint as a single DB TRANSACTION:
     * update the complaint AND write a history row together, then commit.
     * Rolls back if anything fails.
     *
     * Syllabus: JDBC transactions (setAutoCommit / commit / rollback).
     */
    public boolean resolveComplaint(int id, Status oldStatus, String remarks) {
        Connection con = null;
        try {
            con = DBConnection.getConnection();
            con.setAutoCommit(false);                    // begin transaction

            LocalDateTime now = LocalDateTime.now();
            try (PreparedStatement ps = con.prepareStatement(
                    "UPDATE complaint SET status='RESOLVED', actual_resolution=?, remarks=? WHERE complaint_id=?")) {
                ps.setTimestamp(1, Timestamp.valueOf(now));
                ps.setString(2, remarks);
                ps.setInt(3, id);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO complaint_history (complaint_id,old_status,new_status,changed_at,note) " +
                            "VALUES (?,?,?,?,?)")) {
                ps.setInt(1, id);
                ps.setString(2, oldStatus == null ? null : oldStatus.name());
                ps.setString(3, Status.RESOLVED.name());
                ps.setTimestamp(4, Timestamp.valueOf(now));
                ps.setString(5, "Complaint resolved");
                ps.executeUpdate();
            }

            con.commit();                                // both succeeded -> commit
            cache.remove(id);
            return true;
        } catch (SQLException e) {
            System.out.println("  ! Resolve failed, rolling back: " + e.getMessage());
            try { if (con != null) con.rollback(); } catch (SQLException ignore) { }
            return false;
        } finally {
            try { if (con != null) { con.setAutoCommit(true); con.close(); } } catch (SQLException ignore) { }
        }
    }

    public boolean rejectComplaint(int id, Status oldStatus, String reason) {
        String sql = "UPDATE complaint SET status='REJECTED', remarks=? WHERE complaint_id=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, reason);
            ps.setInt(2, id);
            boolean ok = ps.executeUpdate() > 0;
            if (ok) { addHistory(id, oldStatus, Status.REJECTED, "Rejected: " + reason); cache.remove(id); }
            return ok;
        } catch (SQLException e) {
            System.out.println("  ! Reject failed: " + e.getMessage());
            return false;
        }
    }

    public boolean adminDeleteComplaint(int id) {
        try (Connection con = DBConnection.getConnection()) {
            for (String t : new String[]{
                    "DELETE FROM feedback WHERE complaint_id=?",
                    "DELETE FROM inquiry WHERE complaint_id=?",
                    "DELETE FROM complaint_history WHERE complaint_id=?",
                    "DELETE FROM complaint WHERE complaint_id=?"}) {
                try (PreparedStatement ps = con.prepareStatement(t)) {
                    ps.setInt(1, id);
                    ps.executeUpdate();
                }
            }
            cache.remove(id);
            return true;
        } catch (SQLException e) {
            System.out.println("  ! Delete failed: " + e.getMessage());
            return false;
        }
    }

    /** Used by the Undo feature to restore a previous snapshot. */
    public void restoreState(Complaint prev) {
        String sql = "UPDATE complaint SET status=?, priority=?, dept_id=?, team_id=?, " +
                "actual_resolution=?, remarks=? WHERE complaint_id=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, prev.getStatus().name());
            ps.setString(2, prev.getPriority().name());
            if (prev.getDeptId() == null) ps.setNull(3, Types.INTEGER); else ps.setInt(3, prev.getDeptId());
            if (prev.getTeamId() == null) ps.setNull(4, Types.INTEGER); else ps.setInt(4, prev.getTeamId());
            if (prev.getActualResolution() == null) ps.setNull(5, Types.TIMESTAMP);
            else ps.setTimestamp(5, Timestamp.valueOf(prev.getActualResolution()));
            ps.setString(6, prev.getRemarks());
            ps.setInt(7, prev.getComplaintId());
            ps.executeUpdate();
            cache.remove(prev.getComplaintId());
        } catch (SQLException e) {
            System.out.println("  ! Undo failed: " + e.getMessage());
        }
    }

    private boolean simpleUpdate(String sql, String param1, int idParam) {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, param1);
            ps.setInt(2, idParam);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("  ! Update failed: " + e.getMessage());
            return false;
        }
    }

    // ---------------------------------------------------------------
    // History  (DS: MyLinkedList)
    // ---------------------------------------------------------------

    public void addHistory(int complaintId, Status oldStatus, Status newStatus, String note) {
        String sql = "INSERT INTO complaint_history (complaint_id,old_status,new_status,changed_at,note) " +
                "VALUES (?,?,?,?,?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, complaintId);
            ps.setString(2, oldStatus == null ? null : oldStatus.name());
            ps.setString(3, newStatus.name());
            ps.setTimestamp(4, Timestamp.valueOf(LocalDateTime.now()));
            ps.setString(5, note);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.out.println("  ! Could not write history: " + e.getMessage());
        }
    }

    /** Status timeline for one complaint, returned in a custom linked list. */
    public MyLinkedList<String> getHistory(int complaintId) {
        MyLinkedList<String> timeline = new MyLinkedList<>();
        String sql = "SELECT old_status,new_status,changed_at,note FROM complaint_history " +
                "WHERE complaint_id=? ORDER BY history_id";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, complaintId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String from = rs.getString("old_status");
                    String to = rs.getString("new_status");
                    Timestamp ts = rs.getTimestamp("changed_at");
                    timeline.add("[" + ts.toLocalDateTime() + "] " +
                            (from == null ? "" : from + " -> ") + to + "  (" + rs.getString("note") + ")");
                }
            }
        } catch (SQLException e) {
            System.out.println("  ! Could not load history: " + e.getMessage());
        }
        return timeline;
    }

    // ---------------------------------------------------------------
    // Inquiry / chat  (DS: MyLinkedList)
    // ---------------------------------------------------------------

    public void sendInquiry(int complaintId, String sender, String message) {
        String sql = "INSERT INTO inquiry (complaint_id,sender,message,ts) VALUES (?,?,?,?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, complaintId);
            ps.setString(2, sender);
            ps.setString(3, message);
            ps.setTimestamp(4, Timestamp.valueOf(LocalDateTime.now()));
            ps.executeUpdate();
        } catch (SQLException e) {
            System.out.println("  ! Could not send message: " + e.getMessage());
        }
    }

    public MyLinkedList<String> getInquiryThread(int complaintId) {
        MyLinkedList<String> thread = new MyLinkedList<>();
        String sql = "SELECT sender,message,ts FROM inquiry WHERE complaint_id=? ORDER BY message_id";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, complaintId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    thread.add(rs.getString("sender") + ": " + rs.getString("message") +
                            "   (" + rs.getTimestamp("ts").toLocalDateTime() + ")");
                }
            }
        } catch (SQLException e) {
            System.out.println("  ! Could not load messages: " + e.getMessage());
        }
        return thread;
    }

    /**
     * Admin-only: every message a citizen has sent, across all complaints,
     * newest unseen first. Joins citizen + complaint so the admin doesn't
     * need to already know a complaint ID to find it.
     */
    public MyLinkedList<String> getCitizenMessages() {
        MyLinkedList<String> messages = new MyLinkedList<>();
        String sql = "SELECT i.complaint_id, i.message, i.ts, i.seen, " +
                "CONCAT(ci.first_name,' ',ci.last_name) AS citizen_name " +
                "FROM inquiry i " +
                "JOIN complaint c ON i.complaint_id = c.complaint_id " +
                "JOIN citizen ci ON c.citizen_id = ci.citizen_id " +
                "WHERE i.sender = 'CITIZEN' " +
                "ORDER BY i.seen ASC, i.ts DESC";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String tag = rs.getInt("seen") == 0 ? "[NEW] " : "      ";
                messages.add(tag + "Complaint #" + rs.getInt("complaint_id") + " - " +
                        rs.getString("citizen_name") + ": " + rs.getString("message") +
                        "   (" + rs.getTimestamp("ts").toLocalDateTime() + ")");
            }
        } catch (SQLException e) {
            System.out.println("  ! Could not load citizen messages: " + e.getMessage());
        }
        return messages;
    }

    /** Marks every currently-unseen citizen message as seen (call after displaying them). */
    public void markCitizenMessagesSeen() {
        String sql = "UPDATE inquiry SET seen=1 WHERE sender='CITIZEN' AND seen=0";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.executeUpdate();
        } catch (SQLException e) {
            System.out.println("  ! Could not update message status: " + e.getMessage());
        }
    }

    // ---------------------------------------------------------------
    // Feedback
    // ---------------------------------------------------------------

    public boolean addFeedback(int complaintId, int citizenId, int rating, String comment) {
        String sql = "INSERT INTO feedback (complaint_id,citizen_id,rating,comment,fdate) VALUES (?,?,?,?,?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, complaintId);
            ps.setInt(2, citizenId);
            ps.setInt(3, rating);
            ps.setString(4, comment);
            ps.setTimestamp(5, Timestamp.valueOf(LocalDateTime.now()));
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("  ! Could not save feedback: " + e.getMessage());
            return false;
        }
    }

    // ---------------------------------------------------------------
    // Dashboard / reports  (DBMS aggregate functions)
    // ---------------------------------------------------------------

    public int count(String whereClause) {
        String sql = "SELECT COUNT(*) FROM complaint" + (whereClause == null ? "" : " WHERE " + whereClause);
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            System.out.println("  ! Count failed: " + e.getMessage());
        }
        return 0;
    }

    public int countCitizens() {
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM citizen")) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) { /* ignore */ }
        return 0;
    }

    /** Average resolution time in hours (aggregate over resolved complaints). */
    public double avgResolutionHours() {
        String sql = "SELECT AVG(TIMESTAMPDIFF(HOUR, complaint_date, actual_resolution)) " +
                "FROM complaint WHERE actual_resolution IS NOT NULL";
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            if (rs.next()) return rs.getDouble(1);
        } catch (SQLException e) { /* ignore */ }
        return 0;
    }

    /** Department-wise complaint counts (GROUP BY + JOIN). */
    public List<String> departmentWiseCounts() {
        List<String> rows = new ArrayList<>();
        String sql = "SELECT d.name, COUNT(c.complaint_id) AS total " +
                "FROM department d LEFT JOIN complaint c ON d.dept_id=c.dept_id " +
                "GROUP BY d.dept_id, d.name ORDER BY total DESC";
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) rows.add(String.format("%-25s %d", rs.getString("name"), rs.getInt("total")));
        } catch (SQLException e) {
            System.out.println("  ! Report failed: " + e.getMessage());
        }
        return rows;
    }

    /**
     * Department summary read from the SQL VIEW v_department_summary.
     * Syllabus: DBMS Views (Unit-7).
     */
    public List<String> departmentSummaryFromView() {
        List<String> rows = new ArrayList<>();
        String sql = "SELECT department, total_complaints, resolved " +
                "FROM v_department_summary ORDER BY total_complaints DESC";
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                rows.add(String.format("%-25s total=%-3d resolved=%d",
                        rs.getString("department"),
                        rs.getInt("total_complaints"),
                        rs.getInt("resolved")));
            }
        } catch (SQLException e) {
            System.out.println("  ! View report failed (is the view created?): " + e.getMessage());
        }
        return rows;
    }

    /**
     * Dashboard counts fetched through the stored procedure sp_dashboard_counts
     * using a CallableStatement with OUT parameters.
     * Returns { total, pending, resolved, rejected }.
     * Syllabus: JDBC CallableStatement / stored procedures.
     */
    public int[] dashboardCountsViaProcedure() {
        int[] r = {0, 0, 0, 0};
        try (Connection con = DBConnection.getConnection();
             CallableStatement cs = con.prepareCall("{call sp_dashboard_counts(?,?,?,?)}")) {
            cs.registerOutParameter(1, Types.INTEGER);
            cs.registerOutParameter(2, Types.INTEGER);
            cs.registerOutParameter(3, Types.INTEGER);
            cs.registerOutParameter(4, Types.INTEGER);
            cs.execute();
            r[0] = cs.getInt(1);
            r[1] = cs.getInt(2);
            r[2] = cs.getInt(3);
            r[3] = cs.getInt(4);
        } catch (SQLException e) {
            System.out.println("  ! Stored-procedure call failed (is sp_dashboard_counts created?): " + e.getMessage());
        }
        return r;
    }

    /**
     * Reads the audit_log table, which the DATABASE TRIGGERS fill in automatically
     * whenever a complaint or citizen is created/changed. Newest entries first.
     */
    public List<String> getAuditLog() {
        List<String> rows = new ArrayList<>();
        String sql = "SELECT entity, entity_id, action, logged_at FROM audit_log ORDER BY log_id DESC";
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                rows.add(String.format("[%s] %-9s #%-3d %s",
                        rs.getTimestamp("logged_at").toLocalDateTime(),
                        rs.getString("entity"),
                        rs.getInt("entity_id"),
                        rs.getString("action")));
            }
        } catch (SQLException e) {
            System.out.println("  ! Could not read audit log (did you run triggers.sql?): " + e.getMessage());
        }
        return rows;
    }
}