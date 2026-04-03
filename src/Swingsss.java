import javax.swing.*;
import java.awt.*;
import java.sql.*;
import java.util.*;

public class Swingsss {

    static Connection con;
    static String currentUser;

    static JFrame frame;
    static JTextArea outputArea;

    // ================= UI HELPERS =================
    static void initUI() {

        frame = new JFrame("Student Management System - Swing");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(980, 700);
        frame.setLocationRelativeTo(null);
        frame.setLayout(new BorderLayout());

        JLabel topLabel = new JLabel("Student Management System (Swing Version)", SwingConstants.CENTER);
        topLabel.setFont(new Font("SansSerif", Font.BOLD, 20));
        topLabel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        outputArea = new JTextArea();
        outputArea.setEditable(false);
        outputArea.setFont(new Font("Monospaced", Font.PLAIN, 14));
        outputArea.setMargin(new Insets(10, 10, 10, 10));

        JScrollPane scroll = new JScrollPane(outputArea);
        scroll.setBorder(BorderFactory.createTitledBorder("Output"));

        frame.add(topLabel, BorderLayout.NORTH);
        frame.add(scroll, BorderLayout.CENTER);
        frame.setVisible(true);
    }

    static String input(String message) {
        return JOptionPane.showInputDialog(frame, message);
    }

    static String inputPassword(String message) {

        JPasswordField passField = new JPasswordField();

        Object[] panel = {
                message,
                passField
        };

        int result = JOptionPane.showConfirmDialog(
                frame,
                panel,
                "Password Input",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );

        if (result != JOptionPane.OK_OPTION)
            return null;

        return String.valueOf(passField.getPassword());
    }

    static void showMessage(String message) {
        JOptionPane.showMessageDialog(frame, message);
    }

    static void showOutput(String title, String content) {

        outputArea.setText(content);
        outputArea.setCaretPosition(0);

        JTextArea area = new JTextArea(content, 22, 70);
        area.setEditable(false);
        area.setFont(new Font("Monospaced", Font.PLAIN, 13));
        area.setCaretPosition(0);

        JScrollPane pane = new JScrollPane(area);

        JOptionPane.showMessageDialog(
                frame,
                pane,
                title,
                JOptionPane.INFORMATION_MESSAGE
        );
    }

    // ================= DB =================
    static Connection getConnection() {

        try {
            if (con == null) {

                con = DriverManager.getConnection(
                        "jdbc:mysql://127.0.0.1:3307/students?useSSL=false&serverTimezone=UTC",
                        "root",
                        ""
                );

                showMessage("Database Connected");
            }

        } catch (Exception e) {
            e.printStackTrace();
            showMessage("Database Connection Error: " + e.getMessage());
        }

        return con;
    }

    // ================= LOGIN =================
    static String login() {

        try {

            JTextField userField = new JTextField();
            JPasswordField passField = new JPasswordField();

            Object[] fields = {
                    "Username:", userField,
                    "Password:", passField
            };

            int option = JOptionPane.showConfirmDialog(
                    frame,
                    fields,
                    "LOGIN",
                    JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE
            );

            if (option != JOptionPane.OK_OPTION)
                return null;

            String user = userField.getText();
            String pass = String.valueOf(passField.getPassword());

            String sql =
                    "SELECT role FROM users WHERE username=? AND pass=?";

            PreparedStatement ps =
                    getConnection().prepareStatement(sql);

            ps.setString(1, user);
            ps.setString(2, pass);

            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                currentUser = user;

                String role = rs.getString("role");

                showMessage("Login Successful (" + role + ")");
                return role;
            }

            showMessage("Invalid Login");
            return null;

        } catch (Exception e) {
            e.printStackTrace();
            showMessage("Login Error: " + e.getMessage());
            return null;
        }
    }

    // ================= ADMIN =================
    static void adminMenu() {

        while (true) {

            String menuText =
                    "--- ADMIN MENU ---\n" +
                    "1. Add Teacher\n" +
                    "2. Add Student\n" +
                    "3. View Users\n" +
                    "4. Delete User\n" +
                    "5. Lock Student Result\n" +
                    "6. Unlock Student Result\n" +
                    "7. Assign Subject to Teacher\n" +
                    "8. View Overall Topper\n" +
                    "9. Change Teacher Password\n" +
                    "10. View Locked Subjects\n" +
                    "11. Logout\n\n" +
                    "Enter choice:";

            String choiceText = input(menuText);

            if (choiceText == null)
                return;

            int ch;

            try {
                ch = Integer.parseInt(choiceText.trim());
            } catch (Exception ex) {
                showMessage("Invalid Choice");
                continue;
            }

            switch (ch) {

                case 1:
                    addTeacher();
                    break;

                case 2:
                    addStudent();
                    break;

                case 3:
                    viewUsers();
                    break;

                case 4:
                    deleteUser();
                    break;

                case 5:
                    setLock(true);
                    break;

                case 6:
                    setLock(false);
                    break;

                case 7:
                    assignSubject();
                    break;

                case 8:
                    viewOverallTopper();
                    break;

                case 9:
                    changeTeacherPassword();
                    break;

                case 10:
                    viewLockedSubjects();
                    break;

                case 11:
                    return;

                default:
                    showMessage("Invalid Choice");
            }
        }
    }

    static void viewLockedSubjects() {

        try {

            PreparedStatement ps =
                    getConnection().prepareStatement(
                            "SELECT r.roll, s.name, r.locked_by " +
                            "FROM result_status r " +
                            "JOIN subjects s ON r.subject_id = s.id " +
                            "WHERE r.locked = TRUE");

            ResultSet rs = ps.executeQuery();

            boolean found = false;

            StringBuilder out = new StringBuilder();
            out.append("\n--- LOCKED SUBJECTS ---\n\n");
            out.append(String.format("%-6s %-30s %-15s%n", "ROLL", "SUBJECT", "LOCKED_BY"));
            out.append("---------------------------------------------------------------\n");

            while (rs.next()) {

                found = true;

                int roll = rs.getInt(1);
                String sub = rs.getString(2);
                String lockedBy = rs.getString(3);

                out.append(String.format("%-6d %-30s %-15s%n", roll, sub, lockedBy));
            }

            if (!found)
                out.append("All subjects are unlocked\n");

            showOutput("Locked Subjects", out.toString());

        } catch (Exception e) {
            e.printStackTrace();
            showMessage("Error: " + e.getMessage());
        }
    }

    static void changeTeacherPassword() {

        try {

            String user = input("Enter Teacher Username:");
            if (user == null) return;

            String newPass = inputPassword("Enter New Password:");
            if (newPass == null) return;

            PreparedStatement ps =
                    getConnection().prepareStatement(
                            "UPDATE users SET pass=? WHERE username=? AND role='teacher'");

            ps.setString(1, newPass);
            ps.setString(2, user);

            int rows = ps.executeUpdate();

            if (rows > 0)
                showMessage("Password Updated");
            else
                showMessage("Teacher Not Found");

        } catch (Exception e) {
            e.printStackTrace();
            showMessage("Error: " + e.getMessage());
        }
    }

    static void viewOverallTopper() {

        try {

            PreparedStatement ps =
                    getConnection().prepareStatement(
                            "SELECT roll, marks FROM marks");

            ResultSet rs = ps.executeQuery();

            // store total GPA and subject count
            Map<Integer, Integer> totalGpa = new HashMap<>();
            Map<Integer, Integer> count = new HashMap<>();

            while (rs.next()) {

                int roll = rs.getInt(1);
                int marks = rs.getInt(2);

                int gpa;

                if (marks >= 92) gpa = 10;
                else if (marks >= 84) gpa = 9;
                else if (marks >= 76) gpa = 8;
                else if (marks >= 68) gpa = 7;
                else if (marks >= 60) gpa = 6;
                else if (marks >= 52) gpa = 5;
                else if (marks >= 44) gpa = 4;
                else if (marks >= 36) gpa = 3;
                else gpa = 0;

                totalGpa.put(roll, totalGpa.getOrDefault(roll, 0) + gpa);
                count.put(roll, count.getOrDefault(roll, 0) + 1);
            }

            StringBuilder out = new StringBuilder();

            out.append("\n--- OVERALL RANKING (CGPA) ---\n\n");
            out.append(String.format("%-6s %-6s%n", "ROLL", "CGPA"));
            out.append("-------------------\n");

            // calculate CGPA and print
            java.util.List<Integer> rolls = new ArrayList<>(totalGpa.keySet());

            // sort by CGPA DESC
            rolls.sort((a, b) -> {
                double cgpaA = totalGpa.get(a) / (double) count.get(a);
                double cgpaB = totalGpa.get(b) / (double) count.get(b);
                return Double.compare(cgpaB, cgpaA);
            });

            for (int r : rolls) {

                double cgpa = totalGpa.get(r) / (double) count.get(r);

                out.append(String.format("%-6d %-6.2f%n", r, cgpa));
            }

            // topper
            if (!rolls.isEmpty()) {
                int top = rolls.get(0);
                double cgpa = totalGpa.get(top) / (double) count.get(top);

                out.append("\n TOPPER: ").append(top).append(" (CGPA: ").append(cgpa).append(")\n");
            }

            showOutput("Overall Ranking", out.toString());

        } catch (Exception e) {
            e.printStackTrace();
            showMessage("Error: " + e.getMessage());
        }
    }

    static void viewUsers() {

        try {

            String choiceText =
                    input("1. All Users\n2. Only Teachers\n3. Only Students\n\nEnter choice:");

            if (choiceText == null)
                return;

            int choice = Integer.parseInt(choiceText.trim());

            String sql = "";

            if (choice == 1)
                sql = "SELECT u.username, u.role, u.roll, u.subject_id, r.locked_by " +
                        "FROM users u LEFT JOIN result_status r ON u.roll = r.roll";

            else if (choice == 2)
                sql = "SELECT u.username, u.role, u.roll, u.subject_id, r.locked_by " +
                        "FROM users u LEFT JOIN result_status r ON u.roll = r.roll " +
                        "WHERE u.role='teacher'";

            else if (choice == 3)
                sql = "SELECT u.username, u.role, u.roll, u.subject_id, r.locked_by " +
                        "FROM users u LEFT JOIN result_status r ON u.roll = r.roll " +
                        "WHERE u.role='student'";

            else {
                showMessage("Invalid Choice");
                return;
            }

            PreparedStatement ps =
                    getConnection().prepareStatement(sql);

            ResultSet rs = ps.executeQuery();

            StringBuilder out = new StringBuilder();

            out.append("\n--- USERS LIST ---\n\n");
            out.append(String.format("%-12s %-10s %-6s %-8s %-12s%n",
                    "USERNAME", "ROLE", "ROLL", "SUBJECT", "LOCKED_BY"));
            out.append("----------------------------------------------------------\n");

            while (rs.next()) {

                String u = rs.getString(1);
                String r = rs.getString(2);
                int roll = rs.getInt(3);
                int sid = rs.getInt(4);

                String lockedBy = null;

                if (r.equals("student"))
                    lockedBy = rs.getString(5);

                out.append(String.format("%-12s %-10s %-6d %-8d %-12s%n",
                        u, r, roll, sid, lockedBy));
            }

            showOutput("Users List", out.toString());

        } catch (Exception e) {
            e.printStackTrace();
            showMessage("Error: " + e.getMessage());
        }
    }

    static void addStudent() {

        try {

            String rollText = input("Student Roll:");
            if (rollText == null) return;
            int roll = Integer.parseInt(rollText.trim());

            String pass = inputPassword("Password:");
            if (pass == null) return;

            String sql =
                    "INSERT INTO users VALUES (?,?,?,?,NULL)";

            PreparedStatement ps =
                    getConnection().prepareStatement(sql);

            ps.setString(1, String.valueOf(roll));
            ps.setString(2, pass);
            ps.setString(3, "student");
            ps.setInt(4, roll);

            ps.executeUpdate();

            showMessage("Student Added");

        } catch (Exception e) {
            e.printStackTrace();
            showMessage("Error: " + e.getMessage());
        }
    }

    static void addTeacher() {

        try {

            String user = input("Teacher Username:");
            if (user == null) return;

            String pass = inputPassword("Password:");
            if (pass == null) return;

            String sql =
                    "INSERT INTO users VALUES (?,?,?,NULL,NULL)";

            PreparedStatement ps =
                    getConnection().prepareStatement(sql);

            ps.setString(1, user);
            ps.setString(2, pass);
            ps.setString(3, "teacher");

            ps.executeUpdate();

            showMessage("Teacher Added");

        } catch (Exception e) {
            e.printStackTrace();
            showMessage("Error: " + e.getMessage());
        }
    }

    static void deleteUser() {

        try {

            String user = input("Username to Delete:");
            if (user == null) return;

            String sql =
                    "DELETE FROM users WHERE username=?";

            PreparedStatement ps =
                    getConnection().prepareStatement(sql);

            ps.setString(1, user);

            int rows = ps.executeUpdate();

            if (rows > 0)
                showMessage("User Deleted");
            else
                showMessage("User Not Found");

        } catch (Exception e) {
            e.printStackTrace();
            showMessage("Error: " + e.getMessage());
        }
    }

    static void setLock(boolean lock) {

        try {

            String rollText = input("Enter Roll:");
            if (rollText == null) return;
            int roll = Integer.parseInt(rollText.trim());

            String sql;

            if (currentUser.equals("admin")) {

                // CHECK before UNLOCK (admin rule)
                if (!lock) {

                    PreparedStatement check =
                            getConnection().prepareStatement(
                                    "SELECT COUNT(*) FROM result_status WHERE locked=TRUE");

                    ResultSet rsCheck = check.executeQuery();

                    if (rsCheck.next() && rsCheck.getInt(1) > 0) {
                        showMessage("Cannot unlock. Some subjects are still locked by teachers.");
                        return;
                    }
                }

                // ADMIN -> lock/unlock all subjects
                sql = "UPDATE result_status SET locked=?, locked_by=? WHERE roll=?";

                PreparedStatement ps =
                        getConnection().prepareStatement(sql);

                ps.setBoolean(1, lock);
                ps.setString(2, currentUser);
                ps.setInt(3, roll);

                ps.executeUpdate();

                showMessage(lock ? "Result Locked (All Subjects)" : "Result Unlocked (All Subjects)");

            } else {

                // TEACHER -> lock only their subject
                PreparedStatement ps1 =
                        getConnection().prepareStatement(
                                "SELECT subject_id FROM users WHERE username=?");

                ps1.setString(1, currentUser);

                ResultSet rs = ps1.executeQuery();

                if (!rs.next()) {
                    showMessage("No subject assigned");
                    return;
                }

                int sid = rs.getInt(1);

                sql = "UPDATE result_status SET locked=?, locked_by=? WHERE roll=? AND subject_id=?";

                PreparedStatement ps =
                        getConnection().prepareStatement(sql);

                ps.setBoolean(1, lock);
                ps.setString(2, currentUser);
                ps.setInt(3, roll);
                ps.setInt(4, sid);

                ps.executeUpdate();

                showMessage(lock ? "Subject Locked" : "Subject Unlocked");
            }

        } catch (Exception e) {
            e.printStackTrace();
            showMessage("Error: " + e.getMessage());
        }
    }

    static void assignSubject() {

        try {

            String user = input("Enter Teacher Username:");
            if (user == null) return;

            String sidText = input("Enter Subject ID:");
            if (sidText == null) return;
            int sid = Integer.parseInt(sidText.trim());

            String sql =
                    "UPDATE users SET subject_id=? WHERE username=? AND role='teacher'";

            PreparedStatement ps =
                    getConnection().prepareStatement(sql);

            ps.setInt(1, sid);
            ps.setString(2, user);

            int rows = ps.executeUpdate();

            if (rows > 0)
                showMessage("Subject Assigned");
            else
                showMessage("Teacher Not Found");

        } catch (Exception e) {
            e.printStackTrace();
            showMessage("Error: " + e.getMessage());
        }
    }

    // ================= TEACHER =================
    static void teacherMenu() {

        while (true) {

            String menuText =
                    "--- TEACHER MENU ---\n" +
                    "1. Enter Marks\n" +
                    "2. Add Student\n" +
                    "3. Lock Student Result\n" +
                    "4. Unlock Student Result\n" +
                    "5. View Ranking (My Subject)\n" +
                    "6. Reset Password\n" +
                    "7. Logout\n\n" +
                    "Enter choice:";

            String choiceText = input(menuText);

            if (choiceText == null)
                return;

            int ch;

            try {
                ch = Integer.parseInt(choiceText.trim());
            } catch (Exception ex) {
                showMessage("Invalid Choice");
                continue;
            }

            if (ch == 1)
                enterMarks();
            else if (ch == 2)
                addStudent();
            else if (ch == 3)
                setLock(true);
            else if (ch == 4)
                setLock(false);
            else if (ch == 5)
                viewRanking();
            else if (ch == 6)
                resetPassword();
            else
                return;
        }
    }

    static void resetPassword() {

        try {

            String oldPass = inputPassword("Enter Old Password:");
            if (oldPass == null) return;

            // verify old password
            PreparedStatement ps1 =
                    getConnection().prepareStatement(
                            "SELECT * FROM users WHERE username=? AND pass=?");

            ps1.setString(1, currentUser);
            ps1.setString(2, oldPass);

            ResultSet rs = ps1.executeQuery();

            if (!rs.next()) {
                showMessage("Incorrect Old Password");
                return;
            }

            String newPass = inputPassword("Enter New Password:");
            if (newPass == null) return;

            PreparedStatement ps2 =
                    getConnection().prepareStatement(
                            "UPDATE users SET pass=? WHERE username=?");

            ps2.setString(1, newPass);
            ps2.setString(2, currentUser);

            ps2.executeUpdate();

            showMessage("Password Updated Successfully");

        } catch (Exception e) {
            e.printStackTrace();
            showMessage("Error: " + e.getMessage());
        }
    }

    static void viewRanking() {

        try {

            // get teacher subject
            PreparedStatement ps1 =
                    getConnection().prepareStatement(
                            "SELECT subject_id FROM users WHERE username=?");

            ps1.setString(1, currentUser);

            ResultSet rs1 = ps1.executeQuery();

            if (!rs1.next()) {
                showMessage("No subject assigned");
                return;
            }

            int sid = rs1.getInt(1);

            // get students sorted by marks
            PreparedStatement ps2 =
                    getConnection().prepareStatement(
                            "SELECT roll, marks FROM marks WHERE subject_id=? ORDER BY marks DESC");

            ps2.setInt(1, sid);

            ResultSet rs = ps2.executeQuery();

            StringBuilder out = new StringBuilder();

            out.append("\n--- SUBJECT RANKING ---\n\n");
            out.append(String.format("%-6s %-8s %-5s%n", "ROLL", "MARKS", "GPA"));
            out.append("---------------------------\n");

            while (rs.next()) {

                int roll = rs.getInt(1);
                int marks = rs.getInt(2);

                int gpa;

                // 8-mark interval logic
                if (marks >= 92) gpa = 10;
                else if (marks >= 84) gpa = 9;
                else if (marks >= 76) gpa = 8;
                else if (marks >= 68) gpa = 7;
                else if (marks >= 60) gpa = 6;
                else if (marks >= 52) gpa = 5;
                else if (marks >= 44) gpa = 4;
                else if (marks >= 36) gpa = 3;
                else gpa = 0;

                out.append(String.format("%-6d %-8d %-5d%n", roll, marks, gpa));
            }

            showOutput("Subject Ranking", out.toString());

        } catch (Exception e) {
            e.printStackTrace();
            showMessage("Error: " + e.getMessage());
        }
    }

    static void enterMarks() {

        try {

            String rollText = input("Roll:");
            if (rollText == null) return;
            int roll = Integer.parseInt(rollText.trim());

            PreparedStatement subPs =
                    getConnection().prepareStatement(
                            "SELECT * FROM subjects");

            ResultSet subRs = subPs.executeQuery();

            StringBuilder subjectsList = new StringBuilder();
            subjectsList.append("Available Subjects:\n\n");

            while (subRs.next()) {
                subjectsList
                        .append(subRs.getInt(1))
                        .append(" - ")
                        .append(subRs.getString(2))
                        .append("\n");
            }

            String sidText = input(subjectsList + "\nSubject ID:");
            if (sidText == null) return;
            int sid = Integer.parseInt(sidText.trim());

            PreparedStatement checkPs =
                    getConnection().prepareStatement(
                            "SELECT subject_id FROM users WHERE username=?");

            checkPs.setString(1, currentUser);

            ResultSet checkRs = checkPs.executeQuery();

            if (checkRs.next()) {

                int assignedSid = checkRs.getInt(1);

                if (assignedSid != sid) {
                    showMessage("You can only enter marks for your assigned subject!");
                    return;
                }
            }

            String marksText = input("Marks:");
            if (marksText == null) return;
            int marks = Integer.parseInt(marksText.trim());

            if (marks < 0 || marks > 100) {
                showMessage("Invalid Marks");
                return;
            }

            PreparedStatement ps1 =
                    getConnection().prepareStatement(
                            "INSERT IGNORE INTO students VALUES (?)");

            ps1.setInt(1, roll);
            ps1.executeUpdate();

            PreparedStatement checkMarkPs =
                    getConnection().prepareStatement(
                            "SELECT * FROM marks WHERE roll=? AND subject_id=?");

            checkMarkPs.setInt(1, roll);
            checkMarkPs.setInt(2, sid);

            ResultSet markRs = checkMarkPs.executeQuery();

            if (markRs.next()) {

                String choice = input("Marks already exist. Update? (yes/no):");
                if (choice == null) return;

                if (!choice.equalsIgnoreCase("yes")) {
                    showMessage("Update Cancelled");
                    return;
                }
            }

            PreparedStatement ps2 =
                    getConnection().prepareStatement(
                            "REPLACE INTO marks VALUES (?,?,?)");

            ps2.setInt(1, roll);
            ps2.setInt(2, sid);
            ps2.setInt(3, marks);
            ps2.executeUpdate();

            // ensure result_status row exists
            PreparedStatement ps3 =
                    getConnection().prepareStatement(
                            "INSERT IGNORE INTO result_status VALUES (?, ?, FALSE, NULL)");

            ps3.setInt(1, roll);
            ps3.setInt(2, sid);
            ps3.executeUpdate();

            showMessage("Marks Saved");

        } catch (Exception e) {
            e.printStackTrace();
            showMessage("Error: " + e.getMessage());
        }
    }

    // ================= STUDENT =================
    static void studentMenu() {

        while (true) {

            String choiceText =
                    input("--- STUDENT MENU ---\n1. My Report\n2. Logout\n\nEnter choice:");

            if (choiceText == null)
                return;

            int ch;

            try {
                ch = Integer.parseInt(choiceText.trim());
            } catch (Exception ex) {
                showMessage("Invalid Choice");
                continue;
            }

            if (ch == 1)
                viewReport();
            else
                return;
        }
    }

    static void viewReport() {

    try {

        int roll = Integer.parseInt(currentUser);

        // check lock
        PreparedStatement lockPs =
                getConnection().prepareStatement(
                        "SELECT COUNT(*) FROM result_status WHERE roll=? AND locked=TRUE");

        lockPs.setInt(1, roll);

        ResultSet lockRs = lockPs.executeQuery();

        if (lockRs.next() && lockRs.getInt(1) > 0) {

            showMessage("Results Not Published Yet");
            return;
        }

        PreparedStatement ps =
                getConnection().prepareStatement(
                        "SELECT s.name, m.marks FROM marks m " +
                        "JOIN subjects s ON m.subject_id=s.id " +
                        "WHERE m.roll=? ORDER BY m.subject_id");

        ps.setInt(1, roll);

        ResultSet rs = ps.executeQuery();

        boolean found = false;

        StringBuilder out = new StringBuilder();

        out.append("\n=== STUDENT RESULT ===\n\n");

        out.append(String.format("%-35s %-8s %-8s %-5s %-6s%n",
                "SUBJECT", "MARKS", "RESULT", "GPA", "GRADE"));

        out.append("--------------------------------------------------------------------------\n");

        // ✅ for overall GPA
        int totalGpa = 0;
        int count = 0;

        while (rs.next()) {

            found = true;

            String sub = rs.getString(1).toUpperCase();
            int marks = rs.getInt(2);
            int gpa;

            if (marks >= 92) gpa = 10;
            else if (marks >= 84) gpa = 9;
            else if (marks >= 76) gpa = 8;
            else if (marks >= 68) gpa = 7;
            else if (marks >= 60) gpa = 6;
            else if (marks >= 52) gpa = 5;
            else if (marks >= 44) gpa = 4;
            else if (marks >= 36) gpa = 3;
            else gpa = 0;

            // accumulate
            totalGpa += gpa;
            count++;

            String grade;
            if (gpa == 10) grade = "O";
            else if (gpa == 9) grade = "A+";
            else if (gpa == 8) grade = "A";
            else if (gpa == 7) grade = "B+";
            else if (gpa == 6) grade = "B";
            else if (gpa == 5) grade = "C";
            else if (gpa == 4) grade = "D";
            else grade = "F";

            String result = (marks >= 40 ? "PASS" : "FAIL");

            out.append(String.format("%-35s %-8d %-8s %-5d %-6s%n",
                    sub, marks, result, gpa, grade));
        }

        if (!found) {
            out.append("No Records Found\n");
        } else {
            // ✅ overall GPA
            double overallGpa = totalGpa / (double) count;

            // ✅ overall grade
            String overallGrade;
            if (overallGpa >= 9.5) overallGrade = "O";
            else if (overallGpa >= 8.5) overallGrade = "A+";
            else if (overallGpa >= 7.5) overallGrade = "A";
            else if (overallGpa >= 6.5) overallGrade = "B+";
            else if (overallGpa >= 5.5) overallGrade = "B";
            else if (overallGpa >= 4.5) overallGrade = "C";
            else if (overallGpa >= 3.5) overallGrade = "D";
            else overallGrade = "F";

            out.append("\n--------------------------------------------------\n");

            out.append(String.format("OVERALL GPA   : %.2f%n", overallGpa));
            out.append(String.format("OVERALL GRADE : %s%n", overallGrade));
        }

        showOutput("Student Result", out.toString());

    } catch (Exception e) {
        e.printStackTrace();
        showMessage("Error: " + e.getMessage());
    }
}
    // ================= MAIN =================
    public static void main(String[] args) {

        initUI();

        while (true) {

            String role = login();

            if (role == null)
                continue;

            if (role.equals("admin"))
                adminMenu();

            else if (role.equals("teacher"))
                teacherMenu();

            else if (role.equals("student"))
                studentMenu();

            showMessage("Logged Out Successfully");
        }
    }
}
