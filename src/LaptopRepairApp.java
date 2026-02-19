import java.sql.*;
import java.util.Scanner;
import java.time.LocalDate;
public class LaptopRepairApp {
    private static final String DB_URL = "jdbc:mysql://localhost:3306/laptop_repair";
    private static final String DB_USER = "root";
    private static final String DB_PASS = "root";

     Scanner scanner = new Scanner(System.in);

    // ===== STATUS =====
    private static final String STATUS_PENDING = "PENDING";
    private static final String STATUS_RECEIVED = "RECEIVED";
    private static final String STATUS_REJECTED = "REJECTED";

    public static void main(String[] args) {
        LaptopRepairApp r = new LaptopRepairApp();
                r.start();
    }

    // ================= DB CONNECTION =================
    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
    }

    // ================= MAIN MENU =================
    private void start() {
        while (true) {
            System.out.println("=== Laptop Repair Management System ===");
            System.out.println("1 Admin Login");
            System.out.println("2 User Panel");
            System.out.println("3 Exit");
            System.out.print("Choose ");

            switch (scanner.nextLine()) {
                case "1": adminLogin(); break;
                case "2": userPanel(); break;
                case "3": return;
                default: System.out.println("Invalid choice");
            }
        }
    }

    // ================= ADMIN LOGIN =================
    private void adminLogin() {
        System.out.print("Admin username: ");
        String u = scanner.nextLine();
        System.out.print("Admin password: ");
        String p = scanner.nextLine();

        String sql = "SELECT id FROM admin WHERE username=? AND password=?";
        try (Connection c = getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setString(1, u);
            ps.setString(2, p);

            if (ps.executeQuery().next()) {
                System.out.println("Admin login successful");
                adminPanel();
            } else {
                System.out.println("Invalid admin credentials");
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
    }

    // ================= USER PANEL =================
    private void userPanel() {
        while (true) {
            System.out.println("--- User Panel ---");
            System.out.println("1 Add Customer");
            System.out.println("2 Add Repair Request");
            System.out.println("3 View Repair Status");
            System.out.println("4 Back");
            System.out.print("Choose: ");

            switch (scanner.nextLine()) {
                case "1": addCustomer(); break;
                case "2": addRepairRequest(); break;
                case "3": viewRepairStatus(); break;
                case "4": return;
                default: System.out.println("Invalid option");
            }
        }
    }

    // ================= ADMIN PANEL =================
    private void adminPanel() {
        while (true) {
            System.out.println("--- Admin Panel ---");
            System.out.println("1 View Customers");
            System.out.println("2 View Requests (Accept / Reject)");
            System.out.println("3 Update Repair Status");
            System.out.println("4 View Repair Types");
            System.out.println("5 Back");
            System.out.print("Choose: ");

            switch (scanner.nextLine()) {
                case "1": viewCustomers(); break;
                case "2": viewPendingRequests(); break;
                case "3": updateRepairStatus(); break;
                case "4": viewRepairTypes(); break;
                case "5": return;
                default: System.out.println("Invalid option");
            }
        }
    }

    // ================= ADD CUSTOMER =================
    private void addCustomer() {
        System.out.print("Name: ");
        String name = scanner.nextLine();
        System.out.print("Contact: ");
        String contact = scanner.nextLine();
        System.out.print("Laptop Model: ");
        String model = scanner.nextLine();

        String sql = "INSERT INTO customers(name,contact,laptop_model) VALUES(?,?,?)";
        try (Connection c = getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setString(1, name);
            ps.setString(2, contact);
            ps.setString(3, model);
            ps.executeUpdate();
            System.out.println("Customer added successfully");

        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
    }

    // ================= ADD REPAIR REQUEST =================
    private void addRepairRequest() {

        System.out.print("Customer ID: ");
        int customerId = Integer.parseInt(scanner.nextLine());

        if (!exists("customers", customerId)) {
            System.out.println("Customer not found");
            return;
        }

        System.out.println("Available Repair Types:");
        viewRepairTypes();

        System.out.print("Enter Repair Type ID ");
        String[] ids = scanner.nextLine().split(",");

        try (Connection c = getConnection()) {

            String repairSql =
                    "INSERT INTO repairs(customer_id,status,received_date) VALUES(?,?,?)";

            PreparedStatement psRepair =
                    c.prepareStatement(repairSql, Statement.RETURN_GENERATED_KEYS);

            psRepair.setInt(1, customerId);
            psRepair.setString(2, STATUS_PENDING);
            psRepair.setString(3, LocalDate.now().toString());
            psRepair.executeUpdate();

            ResultSet rs = psRepair.getGeneratedKeys();
            rs.next();
            int repairId = rs.getInt(1);

            String detailSql =
                    "INSERT INTO repair_details(repair_id,repair_type_id) VALUES(?,?)";
            PreparedStatement psDetail = c.prepareStatement(detailSql);

            double totalCost = 0;
            for (int i = 0; i < ids.length; i++) {

                int typeId = Integer.parseInt(ids[i].trim());
                totalCost = totalCost + getRepairCost(typeId);

                psDetail.setInt(1, repairId);
                psDetail.setInt(2, typeId);
                psDetail.executeUpdate();
            }


            System.out.println("Repair request sent to admin");
            System.out.println("Total Cost: ₹" + totalCost);

        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
    }

    // ================= VIEW REPAIR STATUS =================
    private void viewRepairStatus() {

        System.out.print("Repair ID: ");
        int id = Integer.parseInt(scanner.nextLine());

        String sql =
                "SELECT c.name, GROUP_CONCAT(rt.repair_name) problems, " +
                        "SUM(rt.cost) total_cost, r.status " +
                        "FROM repairs r " +
                        "JOIN customers c ON r.customer_id=c.id " +
                        "JOIN repair_details rd ON r.id=rd.repair_id " +
                        "JOIN repair_types rt ON rd.repair_type_id=rt.id " +
                        "WHERE r.id=? GROUP BY r.id";

        try (Connection c = getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                System.out.println("Customer: " + rs.getString("name"));
                System.out.println("Problems: " + rs.getString("problems"));
                System.out.println("Total Cost: ₹" + rs.getDouble("total_cost"));
                System.out.println("Status: " + rs.getString("status"));
            } else {
                System.out.println("Repair not found");
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
    }

    // ================= VIEW PENDING REQUESTS =================
    private void viewPendingRequests() {

        String sql =
                "SELECT r.id, c.name, GROUP_CONCAT(rt.repair_name) problems, r.status " +
                        "FROM repairs r " +
                        "JOIN customers c ON r.customer_id=c.id " +
                        "JOIN repair_details rd ON r.id=rd.repair_id " +
                        "JOIN repair_types rt ON rd.repair_type_id=rt.id " +
                        "WHERE r.status='PENDING' GROUP BY r.id";

        try (Connection c = getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            boolean found = false;
            while (rs.next()) {
                found = true;
                System.out.println(
                        "Repair ID: " + rs.getInt("id") +
                                " | Customer: " + rs.getString("name") +
                                " | Problems: " + rs.getString("problems")
                );
            }

            if (!found) {
                System.out.println("No pending requests");
                return;
            }

            System.out.println("1 Accept Request");
            System.out.println("2 Reject Request");
            System.out.print("Choose: ");
            String ch = scanner.nextLine();

            if (ch.equals("1")) changeRequestStatus(STATUS_RECEIVED);
            else if (ch.equals("2")) changeRequestStatus(STATUS_REJECTED);

        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
    }

    private void changeRequestStatus(String status) {
        System.out.print("Enter Repair ID: ");
        int id = Integer.parseInt(scanner.nextLine());

        try (Connection c = getConnection();
             PreparedStatement ps =
                     c.prepareStatement(
                             "UPDATE repairs SET status=? WHERE id=? AND status='PENDING'"
                     )) {

            ps.setString(1, status);
            ps.setInt(2, id);

            if (ps.executeUpdate() > 0)
                System.out.println("Request " + status);
            else
                System.out.println("Invalid Repair ID");

        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
    }

    // ================= UPDATE STATUS =================
    private void updateRepairStatus() {
        System.out.print("Repair ID: ");
        int id = Integer.parseInt(scanner.nextLine());
        System.out.print("New Status: ");
        String status = scanner.nextLine();

        try (Connection c = getConnection();
             PreparedStatement ps =
                     c.prepareStatement("UPDATE repairs SET status=? WHERE id=?")) {

            ps.setString(1, status);
            ps.setInt(2, id);
            ps.executeUpdate();
            System.out.println("Status updated");

        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
    }

    // ================= HELPERS =================
    private void viewCustomers() {
        try (Connection c = getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM customers");
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                System.out.println(
                        rs.getInt("id") + " | " +
                                rs.getString("name") + " | " +
                                rs.getString("laptop_model")
                );
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
    }

    private void viewRepairTypes() {
        try (Connection c = getConnection();
             PreparedStatement ps =
                     c.prepareStatement("SELECT * FROM repair_types");
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                System.out.println(
                        rs.getInt("id") + " | " +
                                rs.getString("repair_name") +
                                " | ₹" + rs.getDouble("cost")
                );
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
    }

    private boolean exists(String table, int id) {
        try (Connection c = getConnection();
             PreparedStatement ps =
                     c.prepareStatement("SELECT 1 FROM " + table + " WHERE id=?")) {
            ps.setInt(1, id);
            return ps.executeQuery().next();
        } catch (SQLException e) {
            return false;
        }
    }

    private double getRepairCost(int id) {
        try (Connection c = getConnection();
             PreparedStatement ps =
                     c.prepareStatement("SELECT cost FROM repair_types WHERE id=?")) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getDouble("cost");
        } catch (SQLException e) {}
        return 0;
    }
}
