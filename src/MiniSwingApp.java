import javax.swing.*;
import java.sql.*;

public class MiniSwingApp {

    static Connection con;

    // ================= DB =================
    static Connection getConnection() {

        try {
            if (con == null) {

                con = DriverManager.getConnection(
                        "jdbc:mysql://127.0.0.1:3306/students?useSSL=false&serverTimezone=UTC",
                        "root",
                        ""
                );
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return con;
    }

    // ================= LOGIN DIALOG =================
    static String login() {

        JTextField userField = new JTextField();
        JPasswordField passField = new JPasswordField();

        Object[] message = {
                "Username:", userField,
                "Password:", passField
        };

        int option = JOptionPane.showConfirmDialog(
                null,
                message,
                "Login",
                JOptionPane.OK_CANCEL_OPTION
        );

        if (option != JOptionPane.OK_OPTION)
            return null;

        try {

            String user = userField.getText();
            String pass =
                    String.valueOf(passField.getPassword());

            String sql =
                    "SELECT role FROM users WHERE username=? AND password=?";

            PreparedStatement ps =
                    getConnection().prepareStatement(sql);

            ps.setString(1, user);
            ps.setString(2, pass);

            ResultSet rs = ps.executeQuery();

            if (rs.next())
                return rs.getString("role");

            JOptionPane.showMessageDialog(null,
                    "Invalid Login");

        } catch (Exception e) {
            e.printStackTrace();
        }

        return null;
    }

    // ================= ACTION DIALOG =================
    static void performAction(String role) {

        try {

            if (role.equals("teacher")) {

                String rollStr =
                        JOptionPane.showInputDialog(
                                "Enter Roll,SubjectID,Marks\nFormat: 228,1,90");

                if (rollStr == null) return;

                String[] parts = rollStr.split(",");

                int roll = Integer.parseInt(parts[0]);
                int sid = Integer.parseInt(parts[1]);
                int marks = Integer.parseInt(parts[2]);

                PreparedStatement ps1 =
                        getConnection().prepareStatement(
                                "INSERT IGNORE INTO students VALUES (?)");

                ps1.setInt(1, roll);
                ps1.executeUpdate();

                PreparedStatement ps2 =
                        getConnection().prepareStatement(
                                "REPLACE INTO marks VALUES (?,?,?)");

                ps2.setInt(1, roll);
                ps2.setInt(2, sid);
                ps2.setInt(3, marks);
                ps2.executeUpdate();

                PreparedStatement ps3 =
                        getConnection().prepareStatement(
                                "INSERT IGNORE INTO result_status VALUES (?, FALSE)");

                ps3.setInt(1, roll);
                ps3.executeUpdate();

                JOptionPane.showMessageDialog(null,
                        "Marks Saved");
            }

            else if (role.equals("student")) {

                String rollStr =
                        JOptionPane.showInputDialog(
                                "Enter Your Roll:");

                if (rollStr == null) return;

                int roll = Integer.parseInt(rollStr);

                PreparedStatement lockPs =
                        getConnection().prepareStatement(
                                "SELECT locked FROM result_status WHERE roll=?");

                lockPs.setInt(1, roll);

                ResultSet lockRs =
                        lockPs.executeQuery();

                if (lockRs.next() &&
                        lockRs.getBoolean(1)) {

                    JOptionPane.showMessageDialog(null,
                            "Results Not Published Yet");
                    return;
                }

                PreparedStatement ps =
                        getConnection().prepareStatement(
                                "SELECT s.name, m.marks FROM marks m " +
                                        "JOIN subjects s ON m.subject_id=s.id " +
                                        "WHERE m.roll=?");

                ps.setInt(1, roll);

                ResultSet rs = ps.executeQuery();

                StringBuilder result =
                        new StringBuilder();

                while (rs.next()) {

                    String sub = rs.getString(1);
                    int marks = rs.getInt(2);

                    String grade =
                            (marks>=75?"A":
                             marks>=60?"B":
                             marks>=40?"C":"Fail");

                    result.append(sub)
                          .append(" | ")
                          .append(marks)
                          .append(" | ")
                          .append(grade)
                          .append("\n");
                }

                if (result.length() == 0)
                    result.append("No Records Found");

                JOptionPane.showMessageDialog(null,
                        result.toString(),
                        "My Report",
                        JOptionPane.INFORMATION_MESSAGE);
            }

            else if (role.equals("admin")) {

                Object[] options = {"Lock", "Unlock"};

                int choice =
                        JOptionPane.showOptionDialog(
                                null,
                                "Choose Action",
                                "Admin",
                                JOptionPane.DEFAULT_OPTION,
                                JOptionPane.INFORMATION_MESSAGE,
                                null,
                                options,
                                options[0]);

                if (choice == -1) return;

                String rollStr =
                        JOptionPane.showInputDialog(
                                "Enter Roll:");

                if (rollStr == null) return;

                int roll = Integer.parseInt(rollStr);

                PreparedStatement ps =
                        getConnection().prepareStatement(
                                "UPDATE result_status SET locked=? WHERE roll=?");

                ps.setBoolean(1, choice == 0);
                ps.setInt(2, roll);

                int rows = ps.executeUpdate();

                if (rows > 0)
                    JOptionPane.showMessageDialog(null,
                            choice == 0 ? "Locked" : "Unlocked");
                else
                    JOptionPane.showMessageDialog(null,
                            "Student Not Found");
            }

        } catch (Exception e) {
            JOptionPane.showMessageDialog(null,
                    "Invalid Input");
        }
    }

    // ================= MAIN =================
    public static void main(String[] args) {

        while (true) {

            String role = login();

            if (role == null)
                break;

            performAction(role);
        }
    }
}
