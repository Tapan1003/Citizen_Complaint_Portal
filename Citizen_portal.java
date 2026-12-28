package app;

import complaintds.MyLinkedList;
import complaintds.MyQueue;
import complaintds.MyStack;
import model.Admin;
import model.Citizen;
import model.Complaint;
import model.Priority;
import model.Status;
import service.AuthService;
import service.ComplaintService;
import service.DepartmentService;
import service.ImageService;
import service.ReportExporter;
import Validation.Session;
import Validation.Validator;

import java.util.List;
import java.util.Map;
import java.util.Scanner;

import java.awt.Desktop;
import java.net.URI;

public class Citizen_portal {

    private static final Scanner in = new Scanner(System.in);
    private static final AuthService auth = new AuthService();
    private static final ComplaintService complaints = new ComplaintService();
    private static final DepartmentService departments = new DepartmentService();
    private static final ImageService images = new ImageService();
    private static final ReportExporter exporter = new ReportExporter();
    private static final Session session = new Session();

    // Undo stack (DS: custom Stack) — snapshots of complaints before an admin change.
    private static final MyStack<Complaint> undoStack = new MyStack<>();

    public static void main(String[] args) {
        System.out.println("========================================");
        System.out.println("   SMART CITIZEN COMPLAINT PORTAL");
        System.out.println("========================================");

        mainMenu();
        System.out.println("\nGoodbye!");
    }

    // ================================================================
    // Main menu
    // ================================================================
    private static void mainMenu() {
        while (true) {
            System.out.println("\n----- MAIN MENU -----");
            System.out.println("1. Citizen Login");
            System.out.println("2. Citizen Register");
            System.out.println("3. Admin Login");
            System.out.println("0. Exit");
            switch (readInt("Choose: ")) {
                case 1: citizenLogin(); break;
                case 2: citizenRegister(); break;
                case 3: adminLogin(); break;
                case 0: return;
                default: System.out.println("Invalid choice.");
            }
        }
    }

    // ================================================================
    // Citizen: register / login
    // ================================================================
    private static void citizenRegister() {
        System.out.println("\n--- Citizen Registration ---");
        Citizen c = new Citizen();
        c.setFirstName(readName("First name: "));
        c.setLastName(readName("Last name: "));

        String email;
        while (true) {
            email = readLine("Email: ");
            if (Validator.isValidEmail(email)) break;
            System.out.println("  Invalid email format.");
        }
        c.setEmail(email);

        String mobile;

        while (true) {

            mobile = readLine("Mobile Number (10 digits): ");

            mobile = "91" + mobile;

            if (Validator.isValidMobile(mobile))
                break;

            System.out.println("Invalid Mobile Number.");
        }

        c.setMobile(mobile);

        String pass;
        while (true) {
            pass = readLine("Password (min 6 chars): ");
            if (Validator.isValidPassword(pass)) break;
            System.out.println("  Password too short.");
        }
        c.setPassword(pass);

        String address;
        while (true) {
            address = readLine("Address: ");
            if (Validator.isValidAddress(address)) break;
            System.out.println("  Address must contain only letters (no digits).");
        }
        c.setAddress(address);

        String city;
        while (true) {
            city = readLine("City: ");
            if (Validator.isValidCity(city)) break;
            System.out.println("  City must contain only letters (no digits).");
        }
        c.setCity(city);

        String state;
        while (true) {
            state = readLine("State: ");
            if (Validator.isValidState(state)) break;
            System.out.println("  State must contain only letters (no digits).");
        }
        c.setState(state);

        String pincode;
        while (true) {
            pincode = readLine("Pincode: ");
            if (Validator.isValidPincode(pincode)) break;
            System.out.println("  Pincode must be exactly 6 digits.");
        }
        c.setPincode(pincode);

        int id = auth.registerCitizen(c);
        if (id > 0) System.out.println("  Registered! Your Citizen ID is " + id + ". You can log in now.");
    }

    private static void citizenLogin() {
        System.out.println("\n--- Citizen Login ---");
        String email = readLine("Email: ");
        if (!Validator.isValidEmail(email)) {
            System.out.println("  Invalid email format.");
            return;
        }
        String pass = readLine("Password: ");
        Citizen c = auth.loginCitizen(email, pass);
        if (c == null) {
            System.out.println("  Invalid credentials.");
            return;
        }
        session.loginCitizen(c);
        System.out.println("  Welcome, " + c.getFullName() + "!");
        citizenMenu();
    }

    // ================================================================
    // Citizen menu
    // ================================================================
    private static void citizenMenu() {
        Citizen me = session.getCurrentCitizen();
        while (session.getCurrentCitizen() != null) {
            System.out.println("\n----- CITIZEN MENU (" + me.getFullName() + ") -----");
            System.out.println("1. Submit Complaint");
            System.out.println("2. View My Complaints");
            System.out.println("3. Track a Complaint");
            System.out.println("4. Edit Complaint (before processing)");
            System.out.println("5. Delete Complaint (before processing)");
            System.out.println("6. Send Message to Admin");
            System.out.println("7. View Message Thread");
            System.out.println("8. Give Feedback");
            System.out.println("9. View Complaint History");
            System.out.println("10. Attach Photo to Complaint");
            System.out.println("11. Download Complaint Photo");
            System.out.println("0. Logout");
            switch (readInt("Choose: ")) {
                case 1: submitComplaint(me); break;
                case 2: viewMyComplaints(me); break;
                case 3: trackComplaint(); break;
                case 4: editComplaint(me); break;
                case 5: deleteComplaint(me); break;
                case 6: sendMessage("CITIZEN"); break;
                case 7: viewThread(); break;
                case 8: giveFeedback(me); break;
                case 9: viewHistory(); break;
                case 10: attachPhoto(me); break;
                case 11: downloadPhoto(me.getCitizenId()); break;
                case 0: session.logoutCitizen(); System.out.println("  Logged out."); break;
                default: System.out.println("Invalid choice.");
            }
        }
    }

    private static void submitComplaint(Citizen me) {
        System.out.println("\n--- Submit Complaint ---");
        System.out.println("Categories:");
        for (int i = 0; i < ComplaintService.CATEGORIES.length; i++) {
            System.out.printf("  %2d. %s%n", i + 1, ComplaintService.CATEGORIES[i]);
        }

        int categoryChoice = readInt("Category number: ");
        if (categoryChoice < 1 || categoryChoice > ComplaintService.CATEGORIES.length) {
            System.out.println("  Invalid category.");
            return;
        }

        // --- AUTOMATIC DEPARTMENT & PRIORITY ASSIGNMENT ---
        String category = ComplaintService.CATEGORIES[categoryChoice - 1]; // Selected category
        String autoDept = complaints.departmentForCategory(category);      // Get mapped dept

        System.out.println("Category Selected: " + category);
        System.out.println("Assigned Department (Automatic): " + autoDept);

        Complaint c = new Complaint();
        c.setCitizenId(me.getCitizenId());
        c.setCategory(category);
        c.setPriority(complaints.autoPriority(category)); // Priority auto-assigned

        // Proceed with setting title, description, location, etc.
        String title = readLine("Title (optional - press Enter to use \"" + c.getCategory() + "\"): ");
        c.setTitle(Validator.isEmpty(title) ? c.getCategory() : title);
        c.setDescription(readLine("Description: "));
        double latitude;

        while (true) {

            try {

                latitude = Double.parseDouble(readLine("Latitude: "));

                if (Validator.isValidLatitude(latitude))
                    break;

                System.out.println("Latitude must be between -90 and 90.");

            }
            catch (Exception e) {

                System.out.println("Enter a valid number.");

            }
        }

        c.setLatitude(latitude);

        double longitude;

        while (true) {

            try {

                longitude = Double.parseDouble(readLine("Longitude: "));

                if (Validator.isValidLongitude(longitude))
                    break;

                System.out.println("Longitude must be between -180 and 180.");

            }
            catch (Exception e) {

                System.out.println("Enter a valid number.");

            }
        }

        c.setLongitude(longitude);

        while (true) {

            String captured = readLine("Captured date/time (yyyy-MM-dd HH:mm) [Enter to skip]: ");

            if (captured.isEmpty())
                break;

            if (Validator.isValidDateTime(captured)) {

                c.setCapturedAt(
                        java.time.LocalDateTime.parse(
                                captured.replace(" ","T")
                        )
                );
                break;
            }

            System.out.println("Invalid Date Format.");
        }
        c.setImagePath(readLine("Image path (optional, Enter to skip): "));

        int id = complaints.submitComplaint(c);
        if (id > 0) {
            System.out.println("  ✓ Complaint #" + id + " submitted successfully.");
            System.out.println("  Auto Department: " + autoDept +
                    " | Auto Priority: " + c.getPriority() +
                    " | Deadline: " + c.getExpectedResolution());
        }
    }

    private static void viewMyComplaints(Citizen me) {
        MyLinkedList<Complaint> list = complaints.getComplaintsByCitizen(me.getCitizenId());
        if (list.isEmpty()) { System.out.println("  You have no complaints yet."); return; }
        System.out.println("\n--- My Complaints ---");
        printHeader();
        for (Complaint c : list) printRow(c);   // iterating a custom linked list
    }

    private static void trackComplaint() {
        int id = readInt("Complaint ID: ");
        Complaint c = complaints.getComplaintById(id);
        if (c == null) { System.out.println("  Not found."); return; }
        printDetail(c);
    }

    private static void editComplaint(Citizen me) {

        int id = readInt("Complaint ID to edit: ");

        Complaint c = complaints.getComplaintById(id);

        if (c == null || c.getCitizenId() != me.getCitizenId()) {
            System.out.println("Not your complaint.");
            return;
        }

        if (!c.getStatus().isEditableByCitizen()) {
            System.out.println("Complaint is already under processing.");
            return;
        }

        String title = readLine("New title [" + c.getTitle() + "]: ");
        if(title.isEmpty())
            title = c.getTitle();

        String desc = readLine("New description: ");

        double latitude;

        while (true) {
            try {
                String input = readLine("Latitude [" + c.getLatitude() + "]: ");

                // Keep old latitude if user presses Enter
                if (input.isEmpty()) {
                    latitude = c.getLatitude();
                    break;
                }

                latitude = Double.parseDouble(input);

                if (Validator.isValidLatitude(latitude)) {
                    break;
                }

                System.out.println("Latitude must be between -90 and 90.");

            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid decimal number.");
            }
        }

        double longitude;

        while (true) {
            try {

                String input = readLine("Longitude [" + c.getLongitude() + "]: ");

                if (input.isEmpty()) {
                    longitude = c.getLongitude();
                    break;
                }

                longitude = Double.parseDouble(input);

                if (Validator.isValidLongitude(longitude))
                    break;

                System.out.println("Longitude must be between -180 and 180.");

            } catch (NumberFormatException e) {

                System.out.println("Please enter a valid decimal number.");

            }
        }

        if(complaints.editComplaint(
                id,
                title,
                desc,
                latitude,
                longitude,
                c.getCapturedAt()))
        {
            System.out.println("Complaint Updated Successfully.");
        }
        else{
            System.out.println("Update Failed.");
        }

    }

    private static void deleteComplaint(Citizen me) {
        int id = readInt("Complaint ID to delete: ");
        if (complaints.deleteComplaint(id, me.getCitizenId()))
            System.out.println("  Deleted.");
        else
            System.out.println("  Could not delete (must be yours and still 'SUBMITTED').");
    }

    private static void sendMessage(String sender) {
        int id = readInt("Complaint ID: ");
        Complaint c = complaints.getComplaintById(id);
        if (c == null) { System.out.println("  Not found."); return; }
        String msg = readNonEmpty("Message: ");
        complaints.sendInquiry(id, sender, msg);
        System.out.println("  Message sent.");
    }

    private static void viewThread() {
        int id = readInt("Complaint ID: ");
        MyLinkedList<String> thread = complaints.getInquiryThread(id);
        if (thread.isEmpty()) { System.out.println("  No messages yet."); return; }
        System.out.println("\n--- Conversation for complaint #" + id + " ---");
        for (String line : thread) System.out.println("  " + line);
    }

    /** Admin-only: every citizen message across all complaints, unseen first. */
    private static void viewCitizenMessages() {
        MyLinkedList<String> messages = complaints.getCitizenMessages();
        if (messages.isEmpty()) { System.out.println("  No citizen messages."); return; }
        System.out.println("\n--- Citizen Messages (all complaints) ---");
        for (String line : messages) System.out.println("  " + line);
        complaints.markCitizenMessagesSeen();
    }

    private static void giveFeedback(Citizen me) {
        int id = readInt("Complaint ID: ");
        Complaint c = complaints.getComplaintById(id);
        if (c == null || c.getCitizenId() != me.getCitizenId()) {
            System.out.println("  Not your complaint / not found.");
            return;
        }
        if (!c.getStatus().allowsFeedback()) {
            System.out.println("  Feedback allowed only after the complaint is resolved/closed.");
            return;
        }
        int rating = readInt("Rating (1-5): ");
        if (rating < 1 || rating > 5) { System.out.println("  Rating must be 1-5."); return; }
        String comment = readLine("Comment: ");
        if (complaints.addFeedback(id, me.getCitizenId(), rating, comment))
            System.out.println("  Thanks for your feedback!");
    }

    private static void viewHistory() {
        int id = readInt("Complaint ID: ");
        MyLinkedList<String> timeline = complaints.getHistory(id);
        if (timeline.isEmpty()) { System.out.println("  No history."); return; }
        System.out.println("\n--- Status Timeline for #" + id + " ---");
        for (String line : timeline) System.out.println("  " + line);
    }

    private static void attachPhoto(Citizen me) {
        int id = readInt("Complaint ID: ");
        Complaint c = complaints.getComplaintById(id);
        if (c == null || c.getCitizenId() != me.getCitizenId()) {
            System.out.println("  Not your complaint / not found.");
            return;
        }
        String path = readNonEmpty("Full path to photo file (e.g. C:\\Users\\you\\Pictures\\pothole.jpg): ");
        images.attachImage(id, me.getCitizenId(), path);
    }

    /** Download a stored photo to a folder. citizenFilter = citizen id, or -1 for admin (any). */
    private static void downloadPhoto(int citizenFilter) {
        int id = readInt("Complaint ID: ");
        if (citizenFilter >= 0) {
            Complaint c = complaints.getComplaintById(id);
            if (c == null || c.getCitizenId() != citizenFilter) {
                System.out.println("  Not your complaint / not found.");
                return;
            }
        }
        String dir = readLine("Save to folder [Enter for 'downloaded_photos']: ");
        if (dir.isEmpty()) dir = "downloaded_photos";
        images.saveImageToFile(id, dir);
    }

    // ================================================================
    // Admin
    // ================================================================
    private static void adminLogin() {
        System.out.println("\n--- Admin Login ---");
        String email = readLine("Email: ");
        if (!Validator.isValidEmail(email)) {
            System.out.println("  Invalid email format.");
            return;
        }
        String pass = readLine("Password: ");
        Admin a = auth.loginAdmin(email, pass);
        if (a == null) { System.out.println("  Invalid credentials."); return; }
        session.loginAdmin();
        System.out.println("  Welcome, " + a.getName() + "!");
        adminMenu();
    }

    private static void adminMenu() {
        while (session.isAdminLoggedIn()) {
            System.out.println("\n----- ADMIN MENU -----");
            System.out.println(" 1. Dashboard");
            System.out.println(" 2. View All Complaints");
            System.out.println(" 3. Process Next (Priority Queue)");
            System.out.println(" 4. Search Complaints");
            System.out.println(" 5. Filter Complaints");
            System.out.println(" 6. Sort & View");
            System.out.println(" 7. Assign Team to Complaint");
            System.out.println(" 8. Change Priority");
            System.out.println(" 9. Update Status");
            System.out.println("10. Resolve Complaint");
            System.out.println("11. Reject Complaint");
            System.out.println("12. Delete Complaint");
            System.out.println("13. Undo Last Action");
            System.out.println("14. View Message Thread (by complaint)");
            System.out.println("15. Reply to Citizen Message");
            System.out.println("16. Reports");
            System.out.println("17. Download Complaint Photo");
            System.out.println("18. Export Complaints to CSV");
            System.out.println("19. View Audit Log (database triggers)");
            System.out.println("20. View Citizen Messages (all complaints)");
            System.out.println("21. View Complaint Details");
            System.out.println(" 0. Logout");
            switch (readInt("Choose: ")) {
                case 1: dashboard(); break;
                case 2: viewAll(); break;
                case 3: processNext(); break;
                case 4: adminSearch(); break;
                case 5: adminFilter(); break;
                case 6: adminSort(); break;
                case 7: assignTeam(); break;
                case 8: changePriority(); break;
                case 9: updateStatus(); break;
                case 10: resolve(); break;
                case 11: reject(); break;
                case 12: adminDelete(); break;
                case 13: undo(); break;
                case 14: viewThread(); break;
                case 15: sendMessage("ADMIN"); break;
                case 16: reports(); break;
                case 17: downloadPhoto(-1); break;   // -1 = admin, any complaint
                case 18: exportCsv(); break;
                case 19: viewAuditLog(); break;
                case 20: viewCitizenMessages(); break;
                case 21:
                    viewComplaintDetails();
                    break;
                case 0: session.logoutAdmin(); System.out.println("  Logged out."); break;
                default: System.out.println("Invalid choice.");
            }
        }
    }

    private static void dashboard() {
        System.out.println("\n===== ADMIN DASHBOARD =====");
        // Core counts come from the stored procedure (CallableStatement / OUT params).
        int[] d = complaints.dashboardCountsViaProcedure();
        System.out.println("(counts via stored procedure sp_dashboard_counts)");
        System.out.println("Total Citizens     : " + complaints.countCitizens());
        System.out.println("Total Complaints   : " + d[0]);
        System.out.println("Pending (open)     : " + d[1]);
        System.out.println("Resolved           : " + d[2]);
        System.out.println("Rejected           : " + d[3]);
        System.out.println("Emergency priority : " + complaints.count("priority='EMERGENCY'"));
        System.out.println("High priority      : " + complaints.count("priority='HIGH'"));
        System.out.printf ("Avg resolution     : %.1f hours%n", complaints.avgResolutionHours());
        System.out.println("\nDepartment-wise counts:");
        for (String row : complaints.departmentWiseCounts()) System.out.println("  " + row);
    }

    private static void viewAll() {
        List<Complaint> all = complaints.getAllComplaints();
        if (all.isEmpty()) { System.out.println("  No complaints."); return; }
        printHeader();
        for (Complaint c : all) printRow(c);
    }

    private static void processNext() {
        MyQueue<Complaint> servicing = complaints.buildServicingOrder();
        if (servicing.isEmpty()) { System.out.println("  Nothing to process."); return; }
        System.out.println("\n--- Servicing order (highest priority first) ---");
        printHeader();
        int rank = 1;
        while (!servicing.isEmpty()) {                 // dequeue from custom queue
            Complaint c = servicing.dequeue();
            System.out.print(rank++ + ") ");
            printRow(c);
        }
        System.out.println("Tip: handle complaint at the top of this list first.");
    }

    private static void adminSearch() {
        System.out.println("Search by: id / category / status / priority / email / name");
        String field = readLine("Field: ").trim().toLowerCase();
        boolean ok = field.equals("id") || field.equals("category") || field.equals("status")
                || field.equals("priority") || field.equals("email") || field.equals("name");
        if (!ok) {
            System.out.println("  Invalid field. Type: id, category, status, priority, email or name.");
            return;
        }
        String value = readNonEmpty("Value: ");
        if (field.equals("priority") && Priority.parse(value) == null) {
            System.out.println("  Invalid priority. Use LOW, MEDIUM, HIGH or EMERGENCY."); return;
        }
        if (field.equals("status") && Status.parse(value) == null) {
            System.out.println("  Invalid status."); return;
        }
        show(complaints.search(field, value));
    }

    private static void adminFilter() {
        System.out.println("Filter by: priority / status / category / dept");
        String field = readLine("Field: ").trim().toLowerCase();
        if (!field.equals("priority") && !field.equals("status")
                && !field.equals("category") && !field.equals("dept")) {
            System.out.println("  Invalid field. Type: priority, status, category or dept.");
            return;
        }
        String value = readNonEmpty("Value: ");
        if (field.equals("priority") && Priority.parse(value) == null) {
            System.out.println("  Invalid priority. Use LOW, MEDIUM, HIGH or EMERGENCY."); return;
        }
        if (field.equals("status") && Status.parse(value) == null) {
            System.out.println("  Invalid status."); return;
        }
        show(complaints.filter(field, value));
    }

    private static void adminSort() {
        List<Complaint> all = complaints.getAllComplaints();
        System.out.println("Sort by: priority / date / status / name / id");
        String key = readLine("Key: ").trim().toLowerCase();
        complaints.sort(all, key);
        show(all);
    }

    private static void assignTeam() {
        int id = pickComplaint();
        if (id < 0) return;
        Complaint c = complaints.getComplaintById(id);

        // Fetch the locked department based on category
        String deptName = complaints.departmentForCategory(c.getCategory());
        if (deptName == null) {
            System.out.println("  ! No department is configured for category '" + c.getCategory() + "'.");
            return;
        }

        Integer deptId = departments.getDeptIdByName(deptName);
        if (deptId == null) {
            System.out.println("  ! Department '" + deptName + "' was not found in database.");
            return;
        }

        System.out.println("  Category: " + c.getCategory());
        System.out.println("  Assigned Department (Auto-Locked): " + deptName);

        // List teams belonging only to this auto-assigned department
        Map<Integer, String> teams = departments.listTeams(deptId);
        if (teams.isEmpty()) {
            System.out.println("  No teams available in " + deptName + ".");
            return;
        }

        System.out.println("Select Team to assign:");
        teams.forEach((k, v) -> System.out.println("  " + k + ". " + v));
        int teamId = readInt("Team ID: ");
        if (!teams.containsKey(teamId)) {
            System.out.println("  Invalid team selection.");
            return;
        }

        pushUndo(id);
        if (complaints.assignDeptTeam(id, deptId, teamId)) {
            System.out.println("  Team #" + teamId + " assigned successfully!");
        }
    }
    private static void changePriority() {
        int id = pickComplaint();
        if (id < 0) return;
        System.out.println("Priority: LOW / MEDIUM / HIGH / EMERGENCY");
        Priority p = Priority.parse(readLine("New priority: "));
        if (p == null) {
            System.out.println("  Invalid priority. Please type LOW, MEDIUM, HIGH or EMERGENCY.");
            return;
        }
        pushUndo(id);
        if (complaints.updatePriority(id, p)) System.out.println("  Priority set to " + p + ".");
    }

    private static void updateStatus() {
        int id = pickComplaint();
        if (id < 0) return;
        Complaint c = complaints.getComplaintById(id);
        System.out.println("Statuses: UNDER_REVIEW, ASSIGNED, ACCEPTED, IN_PROGRESS,");
        System.out.println("          WAITING_FOR_CITIZEN, RESOLVED, CLOSED, REJECTED, REOPENED");
        Status ns = Status.parse(readLine("New status: "));
        if (ns == null) {
            System.out.println("  Invalid status. Please type one of the statuses listed above.");
            return;
        }
        pushUndo(id);
        if (complaints.updateStatus(id, c.getStatus(), ns)) System.out.println("  Status updated to " + ns + ".");
    }

    private static void resolve() {
        int id = pickComplaint();
        if (id < 0) return;
        Complaint c = complaints.getComplaintById(id);
        String remarks = readLine("Resolution remarks: ");
        pushUndo(id);
        if (complaints.resolveComplaint(id, c.getStatus(), remarks))
            System.out.println("  Complaint resolved (committed as a transaction).");
    }

    private static void reject() {
        int id = pickComplaint();
        if (id < 0) return;
        Complaint c = complaints.getComplaintById(id);
        String reason = readNonEmpty("Reason for rejection: ");
        pushUndo(id);
        if (complaints.rejectComplaint(id, c.getStatus(), reason)) System.out.println("  Rejected.");
    }

    private static void adminDelete() {
        int id = pickComplaint();
        if (id < 0) return;
        String sure = readLine("Type YES to permanently delete #" + id + ": ");
        if (sure.equals("YES") && complaints.adminDeleteComplaint(id))
            System.out.println("  Deleted.");
        else
            System.out.println("  Cancelled.");
    }

    private static void undo() {
        if (undoStack.isEmpty()) { System.out.println("  Nothing to undo."); return; }
        Complaint prev = undoStack.pop();
        complaints.restoreState(prev);
        System.out.println("  Undid last change on complaint #" + prev.getComplaintId() + ".");
    }

    private static void reports() {
        System.out.println("\n===== REPORTS =====");
        System.out.println("By priority:");
        for (String p : new String[]{"EMERGENCY", "HIGH", "MEDIUM", "LOW"})
            System.out.println("  " + p + " : " + complaints.count("priority='" + p + "'"));
        System.out.println("Resolved   : " + complaints.count("status='RESOLVED'"));
        System.out.println("Pending    : " + complaints.count("status NOT IN ('RESOLVED','CLOSED','REJECTED')"));
        System.out.printf ("Avg resolution time: %.1f hours%n", complaints.avgResolutionHours());
        System.out.println("\nDepartment-wise (from SQL view v_department_summary):");
        for (String row : complaints.departmentSummaryFromView()) System.out.println("  " + row);
    }

    private static void exportCsv() {
        String path = readLine("Save CSV to [Enter for 'reports/complaints.csv']: ");
        if (path.isEmpty()) path = "reports/complaints.csv";
        exporter.exportComplaintsCsv(complaints.getAllComplaints(), path);
    }

    private static void viewAuditLog() {
        List<String> log = complaints.getAuditLog();
        if (log.isEmpty()) {
            System.out.println("  Audit log is empty (no changes recorded yet).");
            return;
        }
        System.out.println("\n--- AUDIT LOG (auto-recorded by database triggers, newest first) ---");
        for (String line : log) System.out.println("  " + line);
    }

    // ================================================================
    // Shared helpers
    // ================================================================

    /** Take a snapshot of a complaint's current state and push it on the undo stack. */
    private static void pushUndo(int id) {
        Complaint c = complaints.getComplaintById(id);
        if (c == null) return;
        Complaint snap = new Complaint();
        snap.setComplaintId(c.getComplaintId());
        snap.setStatus(c.getStatus());
        snap.setPriority(c.getPriority());
        snap.setDeptId(c.getDeptId());
        snap.setTeamId(c.getTeamId());
        snap.setActualResolution(c.getActualResolution());
        snap.setRemarks(c.getRemarks());
        undoStack.push(snap);
    }

    private static int pickComplaint() {
        int id = readInt("Complaint ID: ");
        if (complaints.getComplaintById(id) == null) {
            System.out.println("  Complaint not found.");
            return -1;
        }
        return id;
    }

    private static void show(List<Complaint> list) {
        if (list == null || list.isEmpty()) { System.out.println("  No matching complaints."); return; }
        printHeader();
        for (Complaint c : list) printRow(c);
    }

    private static final java.time.format.DateTimeFormatter DATE_FMT =
            java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private static String fmtDate(java.time.LocalDateTime d) {
        return d == null ? "-" : d.format(DATE_FMT);
    }

    private static void printHeader() {
        System.out.printf("%-4s %-16s %-10s %-18s %-14s %-17s %-13s %-8s%n",
                "ID", "Category", "Priority", "Status",
                "Department", "Submitted", "Time Left", "GPS");

        System.out.println("-------------------------------------------------------------------------------------------------------------");
    }

    private static void printRow(Complaint c) {

        String gps =
                (c.getLatitude() != 0 && c.getLongitude() != 0)
                        ? "YES"
                        : "NO";

        System.out.printf("%-4d %-16s %-10s %-18s %-14s %-17s %-13s %-8s%n",
                c.getComplaintId(),
                trim(c.getCategory(), 16),
                c.getPriority(),
                c.getStatus(),
                c.getDeptName() == null ? "-" : trim(c.getDeptName(), 14),
                fmtDate(c.getComplaintDate()),
                c.remainingTime(),
                gps);
    }

    private static void printDetail(Complaint c) {
        System.out.println("\n===== Complaint #" + c.getComplaintId() + " =====");
        System.out.println("Category    : " + c.getCategory());
        System.out.println("Title       : " + c.getTitle());
        System.out.println("Description : " + c.getDescription());
        System.out.println("Latitude   : " + c.getLatitude());
        System.out.println("Longitude  : " + c.getLongitude());

        if (c.getLatitude() != 0 && c.getLongitude() != 0) {

            String mapUrl = "https://www.google.com/maps?q="
                    + c.getLatitude()
                    + ","
                    + c.getLongitude();

            System.out.println("Google Maps: " + mapUrl);

        } else {
            System.out.println("Google Maps: Location not available");
        }

        System.out.println("Captured At: " + c.getCapturedAt());


        System.out.println("Captured At: " + c.getCapturedAt());
        System.out.println("Priority    : " + c.getPriority());
        System.out.println("Status      : " + c.getStatus());
        System.out.println("Department  : " + (c.getDeptName() == null ? "Not assigned" : c.getDeptName()));
        System.out.println("Team        : " + (c.getTeamName() == null ? "Not assigned" : c.getTeamName()));
        System.out.println("Submitted   : " + c.getComplaintDate());
        System.out.println("Deadline    : " + c.getExpectedResolution());
        System.out.println("Time left   : " + c.remainingTime());
        System.out.println("Resolved on : " + (c.getActualResolution() == null ? "-" : c.getActualResolution()));
        System.out.println("Remarks     : " + (c.getRemarks() == null ? "-" : c.getRemarks()));
        System.out.println("Photo       : " + (images.hasImage(c.getComplaintId()) ? "attached" : "none"));
    }

    private static String trim(String s, int len) {
        if (s == null) return "-";
        return s.length() <= len ? s : s.substring(0, len - 1) + "…";
    }

    // ---- input helpers ----
    private static String readLine(String prompt) {
        System.out.print(prompt);
        return in.nextLine().trim();
    }

    private static String readNonEmpty(String prompt) {
        while (true) {
            String s = readLine(prompt);
            if (!Validator.isEmpty(s)) return s;
            System.out.println("  This field cannot be empty.");
        }
    }

    /** Reads a name and re-asks until it contains only letters (no digits/symbols). */
    private static String readName(String prompt) {
        while (true) {
            String s = readLine(prompt);
            if (Validator.isValidName(s)) return s;
            System.out.println("  Name can contain only letters (no numbers or symbols).");
        }
    }

    private static int readInt(String prompt) {
        while (true) {
            String s = readLine(prompt);
            try { return Integer.parseInt(s); }
            catch (NumberFormatException e) { System.out.println("  Please enter a number."); }
        }
    }

    private static void openComplaintLocation(Complaint c) {
        try {

            if (c.getLatitude() == 0 || c.getLongitude() == 0) {
                System.out.println("Location not available.");
                return;
            }

            String mapUrl = "https://www.google.com/maps?q="
                    + c.getLatitude()
                    + ","
                    + c.getLongitude();

            Desktop.getDesktop().browse(new URI(mapUrl));

            System.out.println("Opening Google Maps...");

        } catch (Exception e) {
            System.out.println("Unable to open Google Maps.");
            e.printStackTrace();
        }
    }
    private static void viewComplaintDetails() {

        int id = readInt("Complaint ID: ");

        Complaint c = complaints.getComplaintById(id);

        if(c == null){
            System.out.println("Complaint not found.");
            return;
        }

        printDetail(c);
    }
}