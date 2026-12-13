package medisetu;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import medisetu.model.DiagnosticTest;
import medisetu.model.Medicine;
import medisetu.service.MediSetuService;
import medisetu.service.PlatformEngine;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class MainServer {
    public static void main(String[] args) throws IOException {
        MediSetuService service = new MediSetuService();
        PlatformEngine engine = new PlatformEngine();

        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        // 1. GET /api/pharmacies
        server.createContext("/api/pharmacies", exchange -> {
            if (handleCors(exchange)) return;
            Map<String, String> params = parseQuery(exchange.getRequestURI().getQuery());
            Double lat = params.containsKey("lat") ? Double.parseDouble(params.get("lat")) : null;
            Double lng = params.containsKey("lng") ? Double.parseDouble(params.get("lng")) : null;
            sendJson(exchange, 200, service.getPharmaciesJson(lat, lng));
        });

        // 2. GET & POST /api/medicines
        server.createContext("/api/medicines", exchange -> {
            if (handleCors(exchange)) return;
            if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                Map<String, String> data = parseJsonSimple(readBody(exchange));
                Medicine added = service.addMedicine(
                        data.getOrDefault("brandName", "New Medicine"),
                        data.getOrDefault("generic", "Generic"),
                        data.getOrDefault("company", "Pharma BD"),
                        data.getOrDefault("dosageForm", "Tablet"),
                        data.getOrDefault("category", "General"),
                        Double.parseDouble(data.getOrDefault("price", "10.0"))
                );
                sendJson(exchange, 201, added.toJson());
            } else {
                sendJson(exchange, 200, service.getMedicinesJson());
            }
        });

        // 3. GET & POST /api/tests
        server.createContext("/api/tests", exchange -> {
            if (handleCors(exchange)) return;
            if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                Map<String, String> data = parseJsonSimple(readBody(exchange));
                DiagnosticTest added = service.addDiagnosticTest(
                        data.getOrDefault("institution", "Diagnostic Center"),
                        data.getOrDefault("testName", "Lab Test"),
                        data.getOrDefault("department", "Pathology"),
                        Double.parseDouble(data.getOrDefault("fee", "500.0")),
                        data.getOrDefault("availableTime", "9:00 AM - 9:00 PM")
                );
                sendJson(exchange, 201, added.toJson());
            } else {
                sendJson(exchange, 200, service.getTestsJson());
            }
        });

        // 4. AUTH & USERS (Permanent Storage in backend/data/users.json)
        server.createContext("/api/auth", exchange -> {
            if (handleCors(exchange)) return;
            if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                Map<String, String> data = parseJsonSimple(readBody(exchange));
                String action = data.getOrDefault("action", "login");
                if ("register".equalsIgnoreCase(action)) {
                    String res = engine.registerUser(data);
                    sendJson(exchange, res.contains("\"error\"") ? 400 : 201, res);
                } else if ("verify".equalsIgnoreCase(action)) {
                    sendJson(exchange, 200, engine.verifyUserByAdmin(data.get("userId")));
                } else {
                    String res = engine.loginUser(data);
                    sendJson(exchange, res.contains("\"error\"") ? 401 : 200, res);
                }
            } else {
                sendJson(exchange, 200, engine.getUsersJson());
            }
        });

        // 5. DOCTORS & SLOT LIMITS
        server.createContext("/api/doctors", exchange -> {
            if (handleCors(exchange)) return;
            if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                Map<String, String> data = parseJsonSimple(readBody(exchange));
                sendJson(exchange, 201, engine.addOrUpdateDoctor(data));
            } else {
                sendJson(exchange, 200, engine.getDoctorsJson());
            }
        });

        // 6. SMART APPOINTMENTS (6-Hour Booking Limit & 12-Hour Cancel Limit)
        server.createContext("/api/appointments", exchange -> {
            if (handleCors(exchange)) return;
            if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                Map<String, String> data = parseJsonSimple(readBody(exchange));
                String action = data.getOrDefault("action", "book");
                if ("cancel".equalsIgnoreCase(action)) {
                    String res = engine.cancelAppointment(data.get("appointmentId"));
                    sendJson(exchange, res.contains("\"error\"") ? 400 : 200, res);
                } else {
                    String res = engine.bookAppointment(data);
                    sendJson(exchange, res.contains("\"error\"") ? 400 : 201, res);
                }
            } else {
                sendJson(exchange, 200, engine.getAppointmentsJson());
            }
        });

        // 7. B2B ESCROW ORDERS & 2% COMMISSION
        server.createContext("/api/orders", exchange -> {
            if (handleCors(exchange)) return;
            if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                Map<String, String> data = parseJsonSimple(readBody(exchange));
                String action = data.getOrDefault("action", "create");
                if ("green_signal".equalsIgnoreCase(action)) {
                    sendJson(exchange, 200, engine.giveGreenSignal(data.get("orderId")));
                } else {
                    sendJson(exchange, 201, engine.createEscrowOrder(data));
                }
            } else {
                sendJson(exchange, 200, engine.getOrdersJson());
            }
        });

        server.setExecutor(null);
        server.start();
        System.out.println("MediSetu BD Full-Stack Engine running on port " + port + " (Storage Active)");
    }

    private static String readBody(HttpExchange exchange) throws IOException {
        return new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    }

    private static boolean handleCors(HttpExchange exchange) throws IOException {
        exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().add("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        exchange.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type");
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            return true;
        }
        return false;
    }

    private static void sendJson(HttpExchange exchange, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static Map<String, String> parseQuery(String query) {
        Map<String, String> map = new HashMap<>();
        if (query == null || query.isBlank()) return map;
        for (String pair : query.split("&")) {
            String[] kv = pair.split("=");
            if (kv.length == 2) {
                map.put(URLDecoder.decode(kv[0], StandardCharsets.UTF_8),
                        URLDecoder.decode(kv[1], StandardCharsets.UTF_8));
            }
        }
        return map;
    }

    private static Map<String, String> parseJsonSimple(String json) {
        Map<String, String> map = new HashMap<>();
        String clean = json.trim().replaceAll("^\\{|\\}$", "");
        for (String pair : clean.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)")) {
            String[] kv = pair.split(":", 2);
            if (kv.length == 2) {
                String k = kv[0].trim().replaceAll("^\"|\"$", "");
                String v = kv[1].trim().replaceAll("^\"|\"$", "");
                map.put(k, v);
            }
        }
        return map;
    }
}