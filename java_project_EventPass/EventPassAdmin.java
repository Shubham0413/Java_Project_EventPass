import java.util.*;
import java.sql.*;
import java.io.*;

public class EventPassAdmin {

    static Scanner sc = new Scanner(System.in);
    static Connection con;

    static String url = "jdbc:mysql://localhost:3307/eventpass";
    static String dbUser = "root";
    static String dbPass = "";

    // BOOKING CLASS FOR SERIALIZATION
    static class Booking implements Serializable {

        int ticketId, tickets;
        String eventName;
        double amount;

        Booking(int id, String name, int qty, double amount) {
            ticketId = id;
            eventName = name;
            tickets = qty;
            this.amount = amount;
        }

        public String toString() {
            return ticketId + " | " + eventName + " | " +
                   tickets + " | Rs." + amount;
        }
    }

    public static void main(String[] args) {

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            con = DriverManager.getConnection(url, dbUser, dbPass);

            if (login())
                dashboard();

            con.close();
        }
        catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // ADMIN LOGIN
    static boolean login() throws Exception {

        System.out.print("Enter Admin Email: ");
        String email = sc.nextLine();

        System.out.print("Enter Admin Password: ");
        String pass = sc.nextLine();

        String sql = "SELECT * FROM users WHERE email=? AND password=? AND role='ADMIN'";
        PreparedStatement ps = con.prepareStatement(sql);

        ps.setString(1, email);
        ps.setString(2, pass);

        ResultSet rs = ps.executeQuery();

        if (rs.next()) {
            System.out.println("Welcome Admin " + rs.getString("name"));
            rs.close();
            ps.close();
            return true;
        }

        System.out.println("Invalid admin login!");
        rs.close();
        ps.close();
        return false;
    }

    // ADMIN DASHBOARD
    static void dashboard() throws Exception {

        while (true) {
            System.out.println("\n===== ADMIN DASHBOARD =====");
            System.out.println("1. Add Event");
            System.out.println("2. Delete Event");
            System.out.println("3. View Events");
            System.out.println("4. View All Bookings");
            System.out.println("5. Save Serialized Bookings");
            System.out.println("6. Read Serialized Bookings");
            System.out.println("7. Logout");

            System.out.print("Enter choice: ");
            int ch = sc.nextInt();
            sc.nextLine();

            switch (ch) {
                case 1: addEvent(); break;
                case 2: deleteEvent(); break;
                case 3: viewEvents(); break;
                case 4: viewBookings(); break;
                case 5: saveSerialized(); break;
                case 6: readSerialized(); break;
                case 7: return;
                default: System.out.println("Invalid choice!");
            }
        }
    }

    // ADD EVENT
    static void addEvent() throws Exception {

        System.out.print("Enter Event Name: ");
        String name = sc.nextLine();

        System.out.print("Enter Location: ");
        String location = sc.nextLine();

        System.out.print("Enter Date (YYYY-MM-DD): ");
        String date = sc.nextLine();

        System.out.print("Enter Ticket Price: ");
        double price = sc.nextDouble();

        System.out.print("Enter Available Seats: ");
        int seats = sc.nextInt();

        if (price < 0 || seats < 0) {
            System.out.println("Invalid price or seats!");
            return;
        }

        String sql = "INSERT INTO events(event_name,location,event_date,price,seats) VALUES(?,?,?,?,?)";
        PreparedStatement ps = con.prepareStatement(sql);

        ps.setString(1, name);
        ps.setString(2, location);
        ps.setDate(3, java.sql.Date.valueOf(date));
        ps.setDouble(4, price);
        ps.setInt(5, seats);

        ps.executeUpdate();
        System.out.println("Event added successfully!");

        ps.close();
    }

    // DELETE EVENT
    static void deleteEvent() throws Exception {

        viewEvents();

        System.out.print("Enter Event ID to delete: ");
        int id = sc.nextInt();

        String check = "SELECT COUNT(*) FROM bookings WHERE event_id=?";
        PreparedStatement ps = con.prepareStatement(check);
        ps.setInt(1, id);

        ResultSet rs = ps.executeQuery();
        rs.next();

        if (rs.getInt(1) == 0) {
            String sql = "DELETE FROM events WHERE event_id=?";
            PreparedStatement p1 = con.prepareStatement(sql);
            p1.setInt(1, id);

            if (p1.executeUpdate() > 0)
                System.out.println("Event deleted successfully!");
            else
                System.out.println("Event not found!");

            p1.close();
        }
        else {
            System.out.println("Cannot delete! Booking records exist.");
        }

        rs.close();
        ps.close();
    }

    // VIEW EVENTS
    static void viewEvents() throws Exception {

        Statement st = con.createStatement();
        ResultSet rs = st.executeQuery("SELECT * FROM events");

        System.out.println("\n===== ALL EVENTS =====");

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

    // VIEW ALL BOOKINGS
    static void viewBookings() throws Exception {

        String sql = "SELECT b.ticket_id,u.name,e.event_name," +
                     "b.tickets,b.total_amount,b.status " +
                     "FROM bookings b " +
                     "JOIN users u ON b.user_id=u.user_id " +
                     "JOIN events e ON b.event_id=e.event_id";

        Statement st = con.createStatement();
        ResultSet rs = st.executeQuery(sql);

        System.out.println("\n===== ALL BOOKINGS =====");

        while (rs.next()) {
            System.out.println(
                "Ticket: " + rs.getInt("ticket_id") +
                " | User: " + rs.getString("name") +
                " | Event: " + rs.getString("event_name") +
                " | Tickets: " + rs.getInt("tickets") +
                " | Amount: Rs." + rs.getDouble("total_amount") +
                " | Status: " + rs.getString("status")
            );
        }

        rs.close();
        st.close();
    }

    // SAVE ALL BOOKINGS USING SERIALIZATION
    static void saveSerialized() throws Exception {

        ArrayList<Booking> list = new ArrayList<>();

        String sql = "SELECT b.ticket_id,e.event_name,b.tickets," +
                     "b.total_amount FROM bookings b " +
                     "JOIN events e ON b.event_id=e.event_id";

        Statement st = con.createStatement();
        ResultSet rs = st.executeQuery(sql);

        while (rs.next()) {
            list.add(new Booking(
                rs.getInt("ticket_id"),
                rs.getString("event_name"),
                rs.getInt("tickets"),
                rs.getDouble("total_amount")
            ));
        }

        ObjectOutputStream out = new ObjectOutputStream(
            new FileOutputStream("all_bookings.dat")
        );

        out.writeObject(list);
        out.close();

        rs.close();
        st.close();

        System.out.println("All bookings saved successfully!");
    }

    // READ SERIALIZED BOOKINGS
    @SuppressWarnings("unchecked")
    static void readSerialized() throws Exception {

        File file = new File("all_bookings.dat");

        if (!file.exists()) {
            System.out.println("File not found! Save bookings first.");
            return;
        }

        ObjectInputStream in = new ObjectInputStream(
            new FileInputStream(file)
        );

        ArrayList<Booking> list =
            (ArrayList<Booking>) in.readObject();

        System.out.println("\n===== SERIALIZED BOOKINGS =====");

        for (Booking b : list)
            System.out.println(b);

        in.close();
    }
}
