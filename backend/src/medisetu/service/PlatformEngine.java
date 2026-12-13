package medisetu.service;

import com.mongodb.client.*;
import com.mongodb.client.model.ReplaceOptions;
import org.bson.Document;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@SuppressWarnings({"unchecked", "rawtypes"})
public class PlatformEngine {
    private static final Path DATA_DIR = Paths.get("backend", "data");
    private static final Path USERS_FILE = DATA_DIR.resolve("users.json");
    private static final Path DOCTORS_FILE = DATA_DIR.resolve("doctors.json");
    private static final Path APPOINTMENTS_FILE = DATA_DIR.resolve("appointments.json");
    private static final Path ORDERS_FILE = DATA_DIR.resolve("escrow_orders.json");

    private final List users = new ArrayList();
    private final List doctors = new ArrayList();
    private final List appointments = new ArrayList();
    private final List orders = new ArrayList();

    private MongoDatabase mongoDb = null;

    public PlatformEngine() {
        try {
            String mongoUri = System.getenv("MONGODB_URI");
            if (mongoUri != null && !mongoUri.isBlank()) {
                MongoClient client = MongoClients.create(mongoUri);
                mongoDb = client.getDatabase("medisetu_bd");
                System.out.println("Connected to MongoDB Atlas Cloud Database!");
            }
            Files.createDirectories(DATA_DIR);
            loadOrSeedData();
        } catch (Exception e) {
            System.err.println("Storage init error: " + e.getMessage());
        }
    }

    private void loadOrSeedData() throws IOException {
        // 1. USERS
        List dbUsers = loadFromMongo("users");
        if (!dbUsers.isEmpty()) {
            users.addAll(dbUsers);
        } else if (Files.exists(USERS_FILE)) {
            users.addAll(parseJsonArray(Files.readString(USERS_FILE, StandardCharsets.UTF_8)));
            saveList("users", USERS_FILE, users);
        } else {
            users.add(createUserMap("1", "Super Admin", "admin@medisetu.bd", "admin123", "admin", "ADMIN-BD-001", "NID-1990001", "Verified", "Active"));
            users.add(createUserMap("2", "Lazz Pharma (Dhanmondi)", "lazz@medisetu.bd", "1234", "pharmacy", "DGDA-DHK-4421", "NID-1985123", "Verified", "Subscribed (1,500 BDT/mo)"));
            users.add(createUserMap("3", "Square Pharmaceuticals PLC", "square@medisetu.bd", "1234", "company", "MFG-LIC-009", "TIN-8829102", "Verified", "2% Commission Plan"));
            users.add(createUserMap("4", "Popular Diagnostic & Hospital", "popular@medisetu.bd", "1234", "hospital", "DGHS-HSP-771", "DIR-992011", "Verified", "Subscribed (3,000 BDT/mo)"));
            saveList("users", USERS_FILE, users);
        }

        // 2. DOCTORS
        List dbDoctors = loadFromMongo("doctors");
        if (!dbDoctors.isEmpty()) {
            doctors.addAll(dbDoctors);
        } else if (Files.exists(DOCTORS_FILE)) {
            doctors.addAll(parseJsonArray(Files.readString(DOCTORS_FILE, StandardCharsets.UTF_8)));
            saveList("doctors", DOCTORS_FILE, doctors);
        } else {
            String tomorrowChamber = LocalDateTime.now().plusHours(24).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
            String soonChamber = LocalDateTime.now().plusHours(4).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);

            doctors.add(createDoctorMap("101", "Dr. Mahbubur Rahman", "Cardiology (FCPS)", "Popular Hospital, Dhanmondi", "23.7461", "90.3742", "+880 1711-223344", tomorrowChamber, 10, 8));
            doctors.add(createDoctorMap("102", "Prof. Dr. Sharmin Akter", "Gynecology & Obstetrics", "Square Hospital, Panthapath", "23.7529", "90.3816", "+880 1711-556677", tomorrowChamber, 15, 15));
            doctors.add(createDoctorMap("103", "Dr. Tanvir Ahmed", "Medicine & Dengue Specialist", "Uttara Crescent Hospital", "23.8759", "90.3795", "+880 1711-889900", soonChamber, 12, 5));
            saveList("doctors", DOCTORS_FILE, doctors);
        }

        // 3. APPOINTMENTS
        List dbAppts = loadFromMongo("appointments");
        if (!dbAppts.isEmpty()) {
            appointments.addAll(dbAppts);
        } else if (Files.exists(APPOINTMENTS_FILE)) {
            appointments.addAll(parseJsonArray(Files.readString(APPOINTMENTS_FILE, StandardCharsets.UTF_8)));
            saveList("appointments", APPOINTMENTS_FILE, appointments);
        }

        // 4. ORDERS
        List dbOrders = loadFromMongo("orders");
        if (!dbOrders.isEmpty()) {
            orders.addAll(dbOrders);
        } else if (Files.exists(ORDERS_FILE)) {
            orders.addAll(parseJsonArray(Files.readString(ORDERS_FILE, StandardCharsets.UTF_8)));
            saveList("orders", ORDERS_FILE, orders);
        } else {
            Map sampleOrder = new LinkedHashMap();
            sampleOrder.put("id", "ORD-1001");
            sampleOrder.put("pharmacyName", "Lazz Pharma (Dhanmondi)");
            sampleOrder.put("companyName", "Square Pharmaceuticals PLC");
            sampleOrder.put("items", "Seclo 20mg (500 pcs), Fexo 120mg (300 pcs)");
            sampleOrder.put("totalAmount", "5700");
            sampleOrder.put("commission2Percent", "114");
            sampleOrder.put("companyNetAmount", "5586");
            sampleOrder.put("status", "Paid to Escrow");
            orders.add(sampleOrder);
            saveList("orders", ORDERS_FILE, orders);
        }
    }

    // --- 1. AUTHENTICATION & LICENSE REGISTRATION ---
    public synchronized String registerUser(Map data) throws IOException {
        String email = String.valueOf(data.getOrDefault("email", "")).trim().toLowerCase();
        if (email.isEmpty()) return "{\"error\":\"Email is required\"}";

        for (Object obj : users) {
            Map u = (Map) obj;
            if (String.valueOf(u.get("email")).equalsIgnoreCase(email)) {
                return "{\"error\":\"This Gmail is already registered! Please login.\"}";
            }
        }

        String role = String.valueOf(data.getOrDefault("role", "customer"));
        String status = role.equals("customer") ? "Verified" : "Pending Admin Verification";
        String subStatus = role.equals("customer") ? "Free Patient Access"
                : (role.equals("company") ? "2% Sales Commission" : "Subscription Pending");

        Map newUser = createUserMap(
                String.valueOf(System.currentTimeMillis()),
                String.valueOf(data.getOrDefault("name", "User")),
                email,
                String.valueOf(data.getOrDefault("password", "1234")),
                role,
                String.valueOf(data.getOrDefault("licenseNo", "N/A")),
                String.valueOf(data.getOrDefault("ownerId", "N/A")),
                status,
                subStatus
        );
        users.add(newUser);
        saveList("users", USERS_FILE, users);
        return toJsonObject(newUser);
    }

    public synchronized String loginUser(Map data) {
        String email = String.valueOf(data.getOrDefault("email", "")).trim().toLowerCase();
        String password = String.valueOf(data.getOrDefault("password", ""));
        for (Object obj : users) {
            Map u = (Map) obj;
            if (String.valueOf(u.get("email")).equalsIgnoreCase(email) && String.valueOf(u.get("password")).equals(password)) {
                return toJsonObject(u);
            }
        }
        return "{\"error\":\"Invalid Gmail or Password\"}";
    }

    public synchronized String verifyUserByAdmin(String userId) throws IOException {
        for (Object obj : users) {
            Map u = (Map) obj;
            if (String.valueOf(u.get("id")).equals(userId)) {
                u.put("status", "Verified");
                saveList("users", USERS_FILE, users);
                return toJsonObject(u);
            }
        }
        return "{\"error\":\"User not found\"}";
    }

    public String getUsersJson() {
        return toJsonArray(users);
    }

    // --- 2. DOCTOR & SMART APPOINTMENT (6H BOOKING / 12H CANCEL) ---
    public synchronized String addOrUpdateDoctor(Map data) throws IOException {
        int maxPatients = Integer.parseInt(String.valueOf(data.getOrDefault("maxPatients", "10")));
        String chamberTime = String.valueOf(data.getOrDefault("chamberTime",
                LocalDateTime.now().plusHours(24).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)));

        Map doc = createDoctorMap(
                String.valueOf(System.currentTimeMillis()),
                String.valueOf(data.getOrDefault("name", "Dr. New Specialist")),
                String.valueOf(data.getOrDefault("specialty", "General Medicine")),
                String.valueOf(data.getOrDefault("hospital", "MediSetu Partner Hospital")),
                String.valueOf(data.getOrDefault("lat", "23.7465")),
                String.valueOf(data.getOrDefault("lng", "90.3760")),
                String.valueOf(data.getOrDefault("phone", "+880 1700-000000")),
                chamberTime,
                maxPatients,
                maxPatients
        );
        doctors.add(doc);
        saveList("doctors", DOCTORS_FILE, doctors);
        return toJsonObject(doc);
    }

    public synchronized String bookAppointment(Map data) throws IOException {
        String doctorId = String.valueOf(data.get("doctorId"));
        String patientEmail = String.valueOf(data.getOrDefault("patientEmail", "guest@gmail.com"));
        String patientName = String.valueOf(data.getOrDefault("patientName", "Patient"));

        for (Object obj : doctors) {
            Map doc = (Map) obj;
            if (String.valueOf(doc.get("id")).equals(doctorId)) {
                int available = Integer.parseInt(String.valueOf(doc.get("availableSeats")));
                if (available <= 0) {
                    return "{\"error\":\"No seats available! Doctor has reached maximum patient limit.\"}";
                }

                LocalDateTime chamberTime = LocalDateTime.parse(String.valueOf(doc.get("chamberTime")));
                long hoursUntilChamber = Duration.between(LocalDateTime.now(), chamberTime).toHours();
                if (hoursUntilChamber < 6) {
                    return "{\"error\":\"Booking closed! Appointments must be booked at least 6 hours before chamber time.\"}";
                }

                doc.put("availableSeats", String.valueOf(available - 1));
                saveList("doctors", DOCTORS_FILE, doctors);

                Map appt = new LinkedHashMap();
                appt.put("id", "APT-" + (1000 + appointments.size() + 1));
                appt.put("doctorId", doctorId);
                appt.put("doctorName", String.valueOf(doc.get("name")));
                appt.put("hospital", String.valueOf(doc.get("hospital")));
                appt.put("chamberTime", String.valueOf(doc.get("chamberTime")));
                appt.put("patientName", patientName);
                appt.put("patientEmail", patientEmail);
                appt.put("status", "Confirmed");
                appointments.add(appt);
                saveList("appointments", APPOINTMENTS_FILE, appointments);

                return toJsonObject(appt);
            }
        }
        return "{\"error\":\"Doctor not found\"}";
    }

    public synchronized String cancelAppointment(String appointmentId) throws IOException {
        for (Object obj : appointments) {
            Map appt = (Map) obj;
            if (String.valueOf(appt.get("id")).equals(appointmentId) && "Confirmed".equals(appt.get("status"))) {
                LocalDateTime chamberTime = LocalDateTime.parse(String.valueOf(appt.get("chamberTime")));
                long hoursUntilChamber = Duration.between(LocalDateTime.now(), chamberTime).toHours();

                if (hoursUntilChamber < 12) {
                    return "{\"error\":\"Cancellation locked! Appointments can only be cancelled at least 12 hours prior.\"}";
                }

                appt.put("status", "Cancelled");
                saveList("appointments", APPOINTMENTS_FILE, appointments);

                for (Object dObj : doctors) {
                    Map doc = (Map) dObj;
                    if (String.valueOf(doc.get("id")).equals(appt.get("doctorId"))) {
                        int avail = Integer.parseInt(String.valueOf(doc.get("availableSeats")));
                        doc.put("availableSeats", String.valueOf(avail + 1));
                        saveList("doctors", DOCTORS_FILE, doctors);
                        break;
                    }
                }
                return toJsonObject(appt);
            }
        }
        return "{\"error\":\"Active appointment not found\"}";
    }

    public String getDoctorsJson() {
        return toJsonArray(doctors);
    }

    public String getAppointmentsJson() {
        return toJsonArray(appointments);
    }

    // --- 3. B2B ESCROW & 2% COMMISSION ---
    public synchronized String createEscrowOrder(Map data) throws IOException {
        double total = Double.parseDouble(String.valueOf(data.getOrDefault("totalAmount", "1000")));
        double commission = Math.round(total * 0.02 * 100.0) / 100.0;
        double netCompany = Math.round((total - commission) * 100.0) / 100.0;

        Map ord = new LinkedHashMap();
        ord.put("id", "ORD-" + (1000 + orders.size() + 1));
        ord.put("pharmacyName", String.valueOf(data.getOrDefault("pharmacyName", "Verified Pharmacy")));
        ord.put("companyName", String.valueOf(data.getOrDefault("companyName", "Square Pharmaceuticals PLC")));
        ord.put("items", String.valueOf(data.getOrDefault("items", "Medicine Stock Order")));
        ord.put("totalAmount", String.valueOf(total));
        ord.put("commission2Percent", String.valueOf(commission));
        ord.put("companyNetAmount", String.valueOf(netCompany));
        ord.put("status", "Paid to Escrow");
        orders.add(ord);
        saveList("orders", ORDERS_FILE, orders);
        return toJsonObject(ord);
    }

    public synchronized String giveGreenSignal(String orderId) throws IOException {
        for (Object obj : orders) {
            Map ord = (Map) obj;
            if (String.valueOf(ord.get("id")).equals(orderId)) {
                ord.put("status", "Green Signal Verified - 98% Released to Company");
                saveList("orders", ORDERS_FILE, orders);
                return toJsonObject(ord);
            }
        }
        return "{\"error\":\"Order not found\"}";
    }

    public String getOrdersJson() {
        return toJsonArray(orders);
    }

    // --- MONGODB + FILE I/O SYNC ---
    private List loadFromMongo(String collectionName) {
        List result = new ArrayList<>();
        if (mongoDb == null) return result;
        try {
            MongoCollection<Document> col = mongoDb.getCollection(collectionName);
            for (Document doc : col.find()) {
                Map m = new LinkedHashMap();
                for (String key : doc.keySet()) {
                    if (!"_id".equals(key)) {
                        m.put(key, String.valueOf(doc.get(key)));
                    }
                }
                result.add(m);
            }
        } catch (Exception e) {
            System.err.println("MongoDB read error (" + collectionName + "): " + e.getMessage());
        }
        return result;
    }

    private void saveList(String collectionName, Path file, List list) throws IOException {
        Files.writeString(file, toJsonArray(list), StandardCharsets.UTF_8);
        if (mongoDb != null) {
            try {
                MongoCollection<Document> col = mongoDb.getCollection(collectionName);
                for (Object obj : list) {
                    Map<String, Object> m = (Map<String, Object>) obj;
                    String id = String.valueOf(m.get("id"));
                    Document doc = new Document("_id", id);
                    doc.putAll(m);
                    col.replaceOne(new Document("_id", id), doc, new ReplaceOptions().upsert(true));
                }
            } catch (Exception e) {
                System.err.println("MongoDB write error (" + collectionName + "): " + e.getMessage());
            }
        }
    }

    private Map createUserMap(String id, String name, String email, String pass, String role, String lic, String ownerId, String status, String sub) {
        Map m = new LinkedHashMap();
        m.put("id", id);
        m.put("name", name);
        m.put("email", email);
        m.put("password", pass);
        m.put("role", role);
        m.put("licenseNo", lic);
        m.put("ownerId", ownerId);
        m.put("status", status);
        m.put("subscription", sub);
        return m;
    }

    private Map createDoctorMap(String id, String name, String spec, String hosp, String lat, String lng, String phone, String time, int max, int avail) {
        Map m = new LinkedHashMap();
        m.put("id", id);
        m.put("name", name);
        m.put("specialty", spec);
        m.put("hospital", hosp);
        m.put("lat", lat);
        m.put("lng", lng);
        m.put("phone", phone);
        m.put("chamberTime", time);
        m.put("maxPatients", String.valueOf(max));
        m.put("availableSeats", String.valueOf(avail));
        return m;
    }

    private String toJsonObject(Map map) {
        StringBuilder sb = new StringBuilder("{");
        int i = 0;
        for (Object entryObj : map.entrySet()) {
            Map.Entry e = (Map.Entry) entryObj;
            if (i++ > 0) sb.append(",");
            sb.append("\"").append(escape(String.valueOf(e.getKey()))).append("\":\"")
              .append(escape(String.valueOf(e.getValue()))).append("\"");
        }
        return sb.append("}").toString();
    }

    private String toJsonArray(List list) {
        StringBuilder sb = new StringBuilder("[\n");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(",\n");
            sb.append("  ").append(toJsonObject((Map) list.get(i)));
        }
        return sb.append("\n]").toString();
    }

    private List parseJsonArray(String content) {
        List result = new ArrayList();
        String clean = content.trim();
        if (clean.length() < 3) return result;
        clean = clean.substring(1, clean.length() - 1).trim();
        if (clean.isEmpty()) return result;

        String[] objects = clean.split("\\},\\s*\\{");
        for (String obj : objects) {
            String item = obj.replaceAll("^\\{|\\}$", "").trim();
            Map map = new LinkedHashMap();
            for (String pair : item.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)")) {
                String[] kv = pair.split(":", 2);
                if (kv.length == 2) {
                    map.put(kv[0].trim().replaceAll("^\"|\"$", ""),
                            kv[1].trim().replaceAll("^\"|\"$", ""));
                }
            }
            if (!map.isEmpty()) result.add(map);
        }
        return result;
    }

    private String escape(String s) {
        return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}