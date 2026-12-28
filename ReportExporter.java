package service;

import model.Complaint;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.List;

/**
 * Writes complaint reports to a text/CSV file using a character stream.
 * Syllabus: IO / Character Stream (FileWriter + BufferedWriter).
 */
public class ReportExporter {

    /** Export a list of complaints to a CSV file; returns the saved path or null. */
    public String exportComplaintsCsv(List<Complaint> list, String path) {
        File f = new File(path);
        if (f.getParentFile() != null) f.getParentFile().mkdirs();

        try (BufferedWriter bw = new BufferedWriter(new FileWriter(f))) {
            bw.write("ComplaintID,Citizen,Category,Priority,Status,Department,SubmittedOn");
            bw.newLine();
            for (Complaint c : list) {
                bw.write(c.getComplaintId() + "," +
                        safe(c.getCitizenName()) + "," +
                        safe(c.getCategory()) + "," +
                        c.getPriority() + "," +
                        c.getStatus() + "," +
                        safe(c.getDeptName()) + "," +
                        c.getComplaintDate());
                bw.newLine();
            }
            bw.flush();
            System.out.println("  Exported " + list.size() + " complaints to " + f.getAbsolutePath());
            return f.getAbsolutePath();
        } catch (IOException e) {
            System.out.println("  ! Export failed: " + e.getMessage());
            return null;
        }
    }

    /** Remove commas so a value cannot break the CSV layout. */
    private String safe(String s) {
        return s == null ? "" : s.replace(",", " ");
    }
}
