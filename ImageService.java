package service;

import db.DBConnection;

import java.awt.Desktop;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import com.drew.imaging.ImageMetadataReader;
import com.drew.metadata.Metadata;
import com.drew.metadata.exif.GpsDirectory;
import com.drew.lang.GeoLocation;



/**
 * Stores a complaint photo INSIDE the database as a BLOB, and retrieves it back to a file.
 *
 * Syllabus:
 *   - IO Programming: File class + byte streams (FileInputStream / FileOutputStream).
 *   - JDBC Part-2: storing an image / retrieving an image (BLOB).
 */
public class ImageService {

    /** Read a whole file into a byte array using a byte stream (FileInputStream). */
    private byte[] readFileBytes(File f) throws IOException {
        byte[] data = new byte[(int) f.length()];
        try (FileInputStream fis = new FileInputStream(f)) {
            int offset = 0, read;
            while (offset < data.length && (read = fis.read(data, offset, data.length - offset)) != -1) {
                offset += read;
            }
        }
        return data;
    }

    /**
     * Cleans a path the user typed/pasted: trims spaces and removes surrounding
     * single or double quotes (Windows "Copy as path" wraps the path in quotes).
     */
    private String cleanPath(String path) {
        if (path == null) return "";
        path = path.trim();
        if (path.length() >= 2) {
            char first = path.charAt(0), last = path.charAt(path.length() - 1);
            if ((first == '"' && last == '"') || (first == '\'' && last == '\'')) {
                path = path.substring(1, path.length() - 1).trim();
            }
        }
        return path;
    }

    /**
     * Attach a photo to a complaint the citizen owns.
     * The file bytes are read with a byte stream and saved as a BLOB.
     *
     * @param citizenId pass the owner's id (citizen), or -1 to skip the ownership check (admin).
     */
    public boolean attachImage(int complaintId, int citizenId, String filePath) {
        filePath = cleanPath(filePath);            // handle pasted paths wrapped in quotes
        File f = new File(filePath);



        if (!f.exists() || !f.isFile()) {
            System.out.println("  ! File not found: " + filePath);
            return false;
        }

        String sql =
                "UPDATE complaint SET image_data=?, image_name=?, image_path=? WHERE complaint_id=?"
                        + (citizenId >= 0 ? " AND citizen_id=?" : "");
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {


            byte[] data = readFileBytes(f);          // byte-stream read
            ps.setBytes(1, data);
            ps.setString(2, f.getName());
            ps.setString(3, f.getAbsolutePath());

            ps.setInt(4, complaintId);

            if (citizenId >= 0)
                ps.setInt(5, citizenId);

            if (ps.executeUpdate() > 0) {

                System.out.println("Photo stored in database successfully.");
                System.out.println("Photo Size: " + data.length + " bytes");
                return true;
            }
            System.out.println("  ! No matching complaint (or not yours).");
            return false;
        } catch (IOException e) {
            System.out.println("  ! Could not read file: " + e.getMessage());
            return false;
        } catch (SQLException e) {
            System.out.println("  ! Could not store photo: " + e.getMessage());
            return false;
        }
    }

    /**
     * Retrieve the stored photo and write it out to a file using a byte stream (FileOutputStream).
     *
     * @param outputDir folder to save into (the original file name is reused).
     * @return the saved file path, or null if there was no image / an error.
     */
    public String saveImageToFile(int complaintId, String outputDir) {
        outputDir = cleanPath(outputDir);          // handle pasted folder paths wrapped in quotes
        String sql = "SELECT image_name, image_data FROM complaint WHERE complaint_id=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, complaintId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) { System.out.println("  ! Complaint not found."); return null; }

                byte[] data = rs.getBytes("image_data");   // read BLOB
                if (data == null) { System.out.println("  ! No photo attached to this complaint."); return null; }

                String name = rs.getString("image_name");
                if (name == null || name.isEmpty()) name = "complaint_" + complaintId + ".img";

                File dir = new File(outputDir);
                if (!dir.exists()) dir.mkdirs();
                File out = new File(dir, name);

                try (FileOutputStream fos = new FileOutputStream(out)) {
                    fos.write(data);                        // byte-stream write
                }
                System.out.println("  Photo saved to: " + out.getAbsolutePath());
                openInViewer(out);                          // auto-open in the default image viewer
                return out.getAbsolutePath();
            }
        } catch (IOException e) {
            System.out.println("  ! Could not write file: " + e.getMessage());
            return null;
        } catch (SQLException e) {
            System.out.println("  ! Could not read photo: " + e.getMessage());
            return null;
        }
    }

    /** Open a file in the operating system's default viewer (Windows Photos, etc.). */
    private void openInViewer(File file) {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                Desktop.getDesktop().open(file);
                System.out.println("  Opening photo in the default image viewer...");
            }
        } catch (IOException | UnsupportedOperationException e) {
            System.out.println("  (Could not auto-open; open it manually from the path above.)");
        }
    }

    /** True if the complaint has a photo stored. */
    public boolean hasImage(int complaintId) {
        String sql = "SELECT image_name FROM complaint WHERE complaint_id=? AND image_data IS NOT NULL";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, complaintId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            return false;
        }
    }
    public static class ImageLocation {

        private double latitude;
        private double longitude;

        public ImageLocation(double latitude, double longitude) {
            this.latitude = latitude;
            this.longitude = longitude;
        }

        public double getLatitude() {
            return latitude;
        }

        public double getLongitude() {
            return longitude;
        }
    }
}


