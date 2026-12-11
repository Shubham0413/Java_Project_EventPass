
import java.util.*;
import java.sql.*;
import java.io.*;

public class EventPassUser {

    static Scanner sc = new Scanner(System.in);
    static Connection con;
    static int userId;

    static String url = "jdbc:mysql://localhost:3307/eventpass";
    static String dbUser = "root";
    static String dbPass = "";

    public static void main(String[] args) {

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            con = DriverManager.getConnection(url, dbUser, dbPass);

            while (true) {
                System.out.println("\n===== EVENTPASS USER =====");
                System.out.println("1. Register");
                System.out.println("2. Login");
                System.out.println("3. Exit");
                System.out.print("Enter choice: ");

                int ch = sc.nextInt();
                sc.nextLine();

                if (ch == 1)
                    register();
                else if (ch == 2) {
                    if (login())
                        dashboard();
                }
                else if (ch == 3)
                    break;
                else
                    System.out.println("Invalid choice!");
            }

            con.close();
        }
        catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // USER REGISTRATION
    static void register() throws Exception {

        System.out.print("Enter Name: ");
        String name = sc.nextLine();

        System.out.print("Enter Email: ");
        String email = sc.nextLine();

        System.out.print("Enter Password: ");
        String pass = sc.nextLine();

        String sql = "INSERT INTO users(name,email,password) VALUES(?,?,?)";
        PreparedStatement ps = con.prepareStatement(sql);

        ps.setString(1, name);
        ps.setString(2, email);
        ps.setString(3, pass);

        ps.executeUpdate();
        System.out.println("Registration successful!");

        ps.close();
    }

    // USER LOGIN
    static boolean login() throws Exception {

        System.out.print("Enter Email: ");
        String email = sc.nextLine();

        System.out.print("Enter Password: ");
        String pass = sc.nextLine();

        String sql = "SELECT * FROM users WHERE email=? AND password=? AND role='USER'";
        PreparedStatement ps = con.prepareStatement(sql);

        ps.setString(1, email);
        ps.setString(2, pass);

        ResultSet rs = ps.executeQuery();

        if (rs.next()) {
            userId = rs.getInt("user_id");
            System.out.println("Welcome " + rs.getString("name"));
            rs.close();
            ps.close();
            return true;
        }

        System.out.println("Invalid user email or password!");
        rs.close();
        ps.close();
        return false;
    }

    // USER DASHBOARD
    static void dashboard() throws Exception {

        while (true) {
            System.out.println("\n===== USER DASHBOARD =====");
            System.out.println("1. View Events");
            System.out.println("2. Book Tickets");
            System.out.println("3. View My Bookings");
            System.out.println("4. Cancel Booking");
            System.out.println("5. Save Bookings to Text File");
            System.out.println("6. Read Text File");
            System.out.println("7. Logout");
            System.out.print("Enter choice: ");

            int ch = sc.nextInt();

            switch (ch) {
                case 1: viewEvents(); break;
                case 2: bookTickets(); break;
                case 3: viewBookings(); break;
                case 4: cancelBooking(); break;
                case 5: saveFile(); break;
                case 6: readFile(); break;
                case 7: return;
                default: System.out.println("Invalid choice!");
            }
        }
    }

    // VIEW EVENTS
    static void viewEvents() throws Exception {

        Statement st = con.createStatement();
        ResultSet rs = st.executeQuery("SELECT * FROM events");

        System.out.println("\n===== AVAILABLE EVENTS =====");

        while (rs.next()) {
            System.out.println(
                rs.getInt("event_id") + " | " +
                rs.getString("event_name") + " | " +
                rs.getString("location") + " | " +
                rs.getDate("event_date") + " | Rs." +
                rs.getDouble("price") + " | Seats: " +
                rs.getInt("seats")
            );
        }

        rs.close();
        st.close();
    }

    // BOOK TICKETS
    static void bookTickets() throws Exception {

        viewEvents();

        System.out.print("Enter Event ID: ");
        int id = sc.nextInt();

        System.out.print("Enter Number of Tickets: ");
        int qty = sc.nextInt();

        if (qty <= 0) {
            System.out.println("Invalid ticket quantity!");
            return;
        }

        String sql = "SELECT * FROM events WHERE event_id=?";
        PreparedStatement ps = con.prepareStatement(sql);
        ps.setInt(1, id);

        ResultSet rs = ps.executeQuery();

        if (rs.next()) {
            int seats = rs.getInt("seats");
            double price = rs.getDouble("price");

            if (seats >= qty) {
                double total = price * qty;

                try {
                    con.setAutoCommit(false);

                    String update = "UPDATE events SET seats=seats-? WHERE event_id=? AND seats>=?";
                    PreparedStatement p1 = con.prepareStatement(update);
                    p1.setInt(1, qty);
                    p1.setInt(2, id);
                    p1.setInt(3, qty);
                    p1.executeUpdate();

                    String insert = "INSERT INTO bookings(user_id,event_id,tickets,total_amount,status) VALUES(?,?,?,?,?)";
                    PreparedStatement p2 = con.prepareStatement(insert);
                    p2.setInt(1, userId);
                    p2.setInt(2, id);
                    p2.setInt(3, qty);
                    p2.setDouble(4, total);
                    p2.setString(5, "Booked");
                    p2.executeUpdate();

                    con.commit();
                    System.out.println("Tickets booked successfully!");
                    System.out.println("Total Amount: Rs." + total);

                    p1.close();
                    p2.close();
                }
                catch (Exception e) {
                    con.rollback();
                    System.out.println("Booking failed: " + e.getMessage());
                }
                finally {
                    con.setAutoCommit(true);
                }
            }
            else {
                System.out.println("Not enough seats available!");
            }
        }
        else {
            System.out.println("Event not found!");
        }

        rs.close();
        ps.close();
    }

    // VIEW MY BOOKINGS
    static void viewBookings() throws Exception {

        String sql = "SELECT b.ticket_id,e.event_name,b.tickets," +
                     "b.total_amount,b.status FROM bookings b " +
                     "JOIN events e ON b.event_id=e.event_id WHERE b.user_id=?";

        PreparedStatement ps = con.prepareStatement(sql);
        ps.setInt(1, userId);

        ResultSet rs = ps.executeQuery();

        System.out.println("\n===== MY BOOKINGS =====");

        while (rs.next()) {
            System.out.println(
                "Ticket: " + rs.getInt("ticket_id") +
                " | Event: " + rs.getString("event_name") +
                " | Tickets: " + rs.getInt("tickets") +
                " | Amount: Rs." + rs.getDouble("total_amount") +
                " | Status: " + rs.getString("status")
            );
        }

        rs.close();
        ps.close();
    }

    // CANCEL BOOKING
    static void cancelBooking() throws Exception {

        viewBookings();

        System.out.print("Enter Ticket ID: ");
        int id = sc.nextInt();

        String sql = "SELECT * FROM bookings WHERE ticket_id=? " +
                     "AND user_id=? AND status='Booked'";

        PreparedStatement ps = con.prepareStatement(sql);
        ps.setInt(1, id);
        ps.setInt(2, userId);

        ResultSet rs = ps.executeQuery();

        if (rs.next()) {
            int eventId = rs.getInt("event_id");
            int qty = rs.getInt("tickets");

            try {
                con.setAutoCommit(false);

                String update = "UPDATE bookings SET status='Cancelled' WHERE ticket_id=?";
                PreparedStatement p1 = con.prepareStatement(update);
                p1.setInt(1, id);
                p1.executeUpdate();

                String seats = "UPDATE events SET seats=seats+? WHERE event_id=?";
                PreparedStatement p2 = con.prepareStatement(seats);
                p2.setInt(1, qty);
                p2.setInt(2, eventId);
                p2.executeUpdate();

                con.commit();
                System.out.println("Booking cancelled successfully!");

                p1.close();
                p2.close();
            }
            catch (Exception e) {
                con.rollback();
                System.out.println("Cancellation failed: " + e.getMessage());
            }
            finally {
                con.setAutoCommit(true);
            }
        }
        else {
            System.out.println("Invalid ticket or already cancelled!");
        }

        rs.close();
        ps.close();
    }

    // SAVE BOOKINGS TO TEXT FILE
    static void saveFile() throws Exception {

        String sql = "SELECT * FROM bookings WHERE user_id=?";
        PreparedStatement ps = con.prepareStatement(sql);
        ps.setInt(1, userId);

        ResultSet rs = ps.executeQuery();
        FileWriter fw = new FileWriter("user_bookings.txt");

        while (rs.next()) {
            fw.write(
                rs.getInt("ticket_id") + " | " +
                rs.getInt("event_id") + " | " +
                rs.getInt("tickets") + " | " +
                rs.getDouble("total_amount") + " | " +
                rs.getString("status") + "\n"
            );
        }

        fw.close();
        rs.close();
        ps.close();

        System.out.println("Bookings saved to user_bookings.txt!");
    }

    // READ TEXT FILE
    static void readFile() throws Exception {

        File file = new File("user_bookings.txt");

        if (!file.exists()) {
            System.out.println("File not found! Save bookings first.");
            return;
        }

        BufferedReader br = new BufferedReader(new FileReader(file));
        String line;

        System.out.println("\n===== SAVED BOOKINGS =====");

        while ((line = br.readLine()) != null)
            System.out.println(line);

        br.close();
    }
}
