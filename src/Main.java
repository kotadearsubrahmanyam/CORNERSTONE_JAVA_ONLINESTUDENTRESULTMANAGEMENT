import java.sql.*;
import java.util.*;

public class Main {

    static Scanner sc = new Scanner(System.in);
    static Connection con;
    static String currentUser;

    // ================= DB =================
    static Connection getConnection() {

        try {
            if (con == null) {

                con = DriverManager.getConnection(
                        "jdbc:mysql://127.0.0.1:3307/students?useSSL=false&serverTimezone=UTC",
                        "root",
                        ""
                );

                System.out.println("Database Connected");
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return con;
    }

    // ================= LOGIN =================
    static String login() {

        try {

            System.out.println("\n===== LOGIN =====");

            System.out.print("Username: ");
            String user = sc.next();

            System.out.print("Password: ");
            String pass = sc.next();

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

                System.out.println("Login Successful (" + role + ")");
                return role;
            }

            System.out.println("Invalid Login");
            return null;

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    // ================= ADMIN =================
    static void adminMenu() {

        while (true) {
System.out.println("\n--- ADMIN MENU ---");
System.out.println("1. Add Teacher");
System.out.println("2. Add Student");
System.out.println("3. View Users");
System.out.println("4. Delete User");
System.out.println("5. Lock Student Result");
System.out.println("6. Unlock Student Result");
System.out.println("7. Assign Subject to Teacher");
System.out.println("8. View Overall Topper");
System.out.println("9. Change Teacher Password");
System.out.println("10. View Locked Subjects");
System.out.println("11. Logout");

            int ch = sc.nextInt();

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
                    System.out.println("Invalid Choice");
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

        System.out.println("\n--- LOCKED SUBJECTS ---");

        System.out.printf("%-6s %-30s %-15s\n", "ROLL", "SUBJECT", "LOCKED_BY");
        System.out.println("---------------------------------------------------------------");

        while (rs.next()) {

            found = true;

            int roll = rs.getInt(1);
            String sub = rs.getString(2);
            String lockedBy = rs.getString(3);

            System.out.printf("%-6d %-30s %-15s\n", roll, sub, lockedBy);
        }

        if (!found)
            System.out.println("All subjects are unlocked");

    } catch (Exception e) {
        e.printStackTrace();
    }
}
    static void changeTeacherPassword() {

    try {

        System.out.print("Enter Teacher Username: ");
        String user = sc.next();

        System.out.print("Enter New Password: ");
        String newPass = sc.next();

        PreparedStatement ps =
                getConnection().prepareStatement(
                        "UPDATE users SET pass=? WHERE username=? AND role='teacher'");

        ps.setString(1, newPass);
        ps.setString(2, user);

        int rows = ps.executeUpdate();

        if (rows > 0)
            System.out.println("Password Updated");
        else
            System.out.println("Teacher Not Found");

    } catch (Exception e) {
        e.printStackTrace();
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

        System.out.println("\n--- OVERALL RANKING (CGPA) ---");

        System.out.printf("%-6s %-6s\n", "ROLL", "CGPA");
        System.out.println("-------------------");

        // calculate CGPA and print
        List<Integer> rolls = new ArrayList<>(totalGpa.keySet());

        // sort by CGPA DESC
        rolls.sort((a, b) -> {
            double cgpaA = totalGpa.get(a) / (double) count.get(a);
            double cgpaB = totalGpa.get(b) / (double) count.get(b);
            return Double.compare(cgpaB, cgpaA);
        });

        for (int r : rolls) {

            double cgpa = totalGpa.get(r) / (double) count.get(r);

            System.out.printf("%-6d %-6.2f\n", r, cgpa);
        }

        // topper
        if (!rolls.isEmpty()) {
            int top = rolls.get(0);
            double cgpa = totalGpa.get(top) / (double) count.get(top);

            System.out.println("\n TOPPER: " + top + " (CGPA: " + cgpa + ")");
        }

    } catch (Exception e) {
        e.printStackTrace();
    }
}
   static void viewUsers() {

    try {

        System.out.println("\n1. All Users");
        System.out.println("2. Only Teachers");
        System.out.println("3. Only Students");

        int choice = sc.nextInt();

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
            System.out.println("Invalid Choice");
            return;
        }

        PreparedStatement ps =
                getConnection().prepareStatement(sql);

        ResultSet rs = ps.executeQuery();

        System.out.println("\n--- USERS LIST ---");

        // 🔥 CHANGED (header)
        System.out.printf("%-12s %-10s %-6s %-8s %-12s\n",
                "USERNAME", "ROLE", "ROLL", "SUBJECT", "LOCKED_BY");
        System.out.println("----------------------------------------------------------");

        while (rs.next()) {

            String u = rs.getString(1);
            String r = rs.getString(2);
            int roll = rs.getInt(3);
            int sid = rs.getInt(4);

            String lockedBy = null;

            if (r.equals("student"))
                lockedBy = rs.getString(5);

            // 🔥 CHANGED (row print)
            System.out.printf("%-12s %-10s %-6d %-8d %-12s\n",
                    u, r, roll, sid, lockedBy);
        }

    } catch (Exception e) {
        e.printStackTrace();
    }
}

    static void addStudent() {

    try {

        System.out.print("Student Roll: ");
        int roll = sc.nextInt();

        System.out.print("Password: ");
        String pass = sc.next();

        String sql =
                "INSERT INTO users VALUES (?,?,?,?,NULL)";

        PreparedStatement ps =
                getConnection().prepareStatement(sql);

        ps.setString(1, String.valueOf(roll));
        ps.setString(2, pass);
        ps.setString(3, "student");
        ps.setInt(4, roll);

        ps.executeUpdate();

        System.out.println("Student Added");

    } catch (Exception e) {
        e.printStackTrace();
    }
}
    static void addTeacher() {

        try {

            System.out.print("Teacher Username: ");
            String user = sc.next();

            System.out.print("Password: ");
            String pass = sc.next();

String sql =
        "INSERT INTO users VALUES (?,?,?,NULL,NULL)";

            PreparedStatement ps =
                    getConnection().prepareStatement(sql);

            ps.setString(1, user);
            ps.setString(2, pass);
            ps.setString(3, "teacher");

            ps.executeUpdate();

            System.out.println("Teacher Added");

        } catch (Exception e) {
    e.printStackTrace();
}
    }

    static void deleteUser() {

        try {

            System.out.print("Username to Delete: ");
            String user = sc.next();

            String sql =
                    "DELETE FROM users WHERE username=?";

            PreparedStatement ps =
                    getConnection().prepareStatement(sql);

            ps.setString(1, user);

            int rows = ps.executeUpdate();

            if (rows > 0)
                System.out.println("User Deleted");
            else
                System.out.println("User Not Found");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

  static void setLock(boolean lock) {

    try {

        System.out.print("Enter Roll: ");
        int roll = sc.nextInt();

        String sql;

        if (currentUser.equals("admin")) {

            // 🔥 CHECK before UNLOCK (admin rule)
            if (!lock) {

                PreparedStatement check =
                        getConnection().prepareStatement(
                                "SELECT COUNT(*) FROM result_status WHERE locked=TRUE");

                ResultSet rsCheck = check.executeQuery();

                if (rsCheck.next() && rsCheck.getInt(1) > 0) {
                    System.out.println("Cannot unlock. Some subjects are still locked by teachers.");
                    return;
                }
            }

            // ADMIN → lock/unlock all subjects
            sql = "UPDATE result_status SET locked=?, locked_by=? WHERE roll=?";

            PreparedStatement ps =
                    getConnection().prepareStatement(sql);

            ps.setBoolean(1, lock);
            ps.setString(2, currentUser);
            ps.setInt(3, roll);

            ps.executeUpdate();

            System.out.println(lock ? "Result Locked (All Subjects)" : "Result Unlocked (All Subjects)");

        } else {

            // TEACHER → lock only their subject
            PreparedStatement ps1 =
                    getConnection().prepareStatement(
                            "SELECT subject_id FROM users WHERE username=?");

            ps1.setString(1, currentUser);

            ResultSet rs = ps1.executeQuery();

            if (!rs.next()) {
                System.out.println("No subject assigned");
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

            System.out.println(lock ? "Subject Locked" : "Subject Unlocked");
        }

    } catch (Exception e) {
        e.printStackTrace();
    }
}
    static void assignSubject() {

    try {

        System.out.print("Enter Teacher Username: ");
        String user = sc.next();

        System.out.print("Enter Subject ID: ");
        int sid = sc.nextInt();

        String sql =
                "UPDATE users SET subject_id=? WHERE username=? AND role='teacher'";

        PreparedStatement ps =
                getConnection().prepareStatement(sql);

        ps.setInt(1, sid);
        ps.setString(2, user);

        int rows = ps.executeUpdate();

        if (rows > 0)
            System.out.println("Subject Assigned");
        else
            System.out.println("Teacher Not Found");

    } catch (Exception e) {
        e.printStackTrace();
    }
}

    // ================= TEACHER =================
static void teacherMenu() {

    while (true) {

System.out.println("1. Enter Marks");
System.out.println("2. Add Student");
System.out.println("3. Lock Student Result");
System.out.println("4. Unlock Student Result");
System.out.println("5. View Ranking (My Subject)");
System.out.println("6. Reset Password");   // 🔥 NEW
System.out.println("7. Logout");

        int ch = sc.nextInt();

        if (ch == 1)
            enterMarks();
        else if (ch == 2)
            addStudent();
        else if (ch == 3)
            setLock(true);
        else if (ch == 4)
            setLock(false);
        else if (ch == 5)
            viewRanking();   // 🔥 NEW
else if (ch == 6)
    resetPassword();
else
    return;
    }
}

static void resetPassword() {

    try {

        System.out.print("Enter Old Password: ");
        String oldPass = sc.next();

        // verify old password
        PreparedStatement ps1 =
                getConnection().prepareStatement(
                        "SELECT * FROM users WHERE username=? AND pass=?");

        ps1.setString(1, currentUser);
        ps1.setString(2, oldPass);

        ResultSet rs = ps1.executeQuery();

        if (!rs.next()) {
            System.out.println("Incorrect Old Password");
            return;
        }

        System.out.print("Enter New Password: ");
        String newPass = sc.next();

        PreparedStatement ps2 =
                getConnection().prepareStatement(
                        "UPDATE users SET pass=? WHERE username=?");

        ps2.setString(1, newPass);
        ps2.setString(2, currentUser);

        ps2.executeUpdate();

        System.out.println("Password Updated Successfully");

    } catch (Exception e) {
        e.printStackTrace();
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
            System.out.println("No subject assigned");
            return;
        }

        int sid = rs1.getInt(1);

        // get students sorted by marks
        PreparedStatement ps2 =
                getConnection().prepareStatement(
                        "SELECT roll, marks FROM marks WHERE subject_id=? ORDER BY marks DESC");

        ps2.setInt(1, sid);

        ResultSet rs = ps2.executeQuery();

        System.out.println("\n--- SUBJECT RANKING ---");

        System.out.printf("%-6s %-8s %-5s\n", "ROLL", "MARKS", "GPA");
        System.out.println("---------------------------");

        while (rs.next()) {

            int roll = rs.getInt(1);
            int marks = rs.getInt(2);

            int gpa;

            // 🔥 8-mark interval logic
            if (marks >= 92) gpa = 10;
            else if (marks >= 84) gpa = 9;
            else if (marks >= 76) gpa = 8;
            else if (marks >= 68) gpa = 7;
            else if (marks >= 60) gpa = 6;
            else if (marks >= 52) gpa = 5;
            else if (marks >= 44) gpa = 4;
            else if (marks >= 36) gpa = 3;
            else gpa = 0;

            System.out.printf("%-6d %-8d %-5d\n", roll, marks, gpa);
        }

    } catch (Exception e) {
        e.printStackTrace();
    }
}

    static void enterMarks() {

        try {

            System.out.print("Roll: ");
            int roll = sc.nextInt();
PreparedStatement subPs =
        getConnection().prepareStatement(
                "SELECT * FROM subjects");

ResultSet subRs = subPs.executeQuery();

System.out.println("Available Subjects:");

while (subRs.next()) {
    System.out.println(subRs.getInt(1) + " - " + subRs.getString(2));
}

System.out.print("Subject ID: ");
int sid = sc.nextInt();
            PreparedStatement checkPs =
        getConnection().prepareStatement(
                "SELECT subject_id FROM users WHERE username=?");

checkPs.setString(1, currentUser);

ResultSet checkRs = checkPs.executeQuery();

if (checkRs.next()) {

    int assignedSid = checkRs.getInt(1);

    if (assignedSid != sid) {
        System.out.println("You can only enter marks for your assigned subject!");
        return;
    }
}

            System.out.print("Marks: ");
            int marks = sc.nextInt();

            if (marks < 0 || marks > 100) {
                System.out.println("Invalid Marks");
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

    System.out.print("Marks already exist. Update? (yes/no): ");
    String choice = sc.next();

    if (!choice.equalsIgnoreCase("yes")) {
        System.out.println("Update Cancelled");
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

            System.out.println("Marks Saved");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ================= STUDENT =================
    static void studentMenu() {

        while (true) {

            System.out.println("\n--- STUDENT MENU ---");
            System.out.println("1. My Report");
            System.out.println("2. Logout");

            int ch = sc.nextInt();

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

            System.out.println("Results Not Published Yet");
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

        System.out.println("\n--- MY REPORT ---");
System.out.printf("%-30s %-8s %-8s %-8s\n", "SUBJECT", "MARKS", "RESULT","GPA");
System.out.println("-------------------------------------------------------------------");

        while (rs.next()) {

            found = true;

            String sub = rs.getString(1);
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

            String result =
                    (marks >= 40 ? "PASS" : "FAIL");

 System.out.printf("%-30s %-8d %-8s %-5d\n", sub, marks, result, gpa);
        }

        if (!found)
            System.out.println("No Records Found");

    } catch (Exception e) {
        e.printStackTrace();
    }
}

    // ================= MAIN =================
    public static void main(String[] args) {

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

            System.out.println("\nLogged Out Successfully\n");
        }
    }
}
