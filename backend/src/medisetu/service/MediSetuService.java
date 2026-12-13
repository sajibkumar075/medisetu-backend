package medisetu.service;

import medisetu.model.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class MediSetuService {
    // Polymorphic list: stores subclasses of HealthcareEntity
    private final List<HealthcareEntity> institutions = new ArrayList<>();
    private final List<Medicine> medicines = new ArrayList<>();
    private final List<DiagnosticTest> diagnosticTests = new ArrayList<>();

    public MediSetuService() {
        seedInitialData();
    }

    private void seedInitialData() {
        // Seed Pharmacies (Inheritance + Polymorphism)
        Pharmacy p1 = new Pharmacy(1, "Lazz Pharma - Dhanmondi", "Dhanmondi",
                "House 12, Road 5, Dhanmondi, Dhaka", "DGDA-2026-8841", 23.7461, 90.3742, "Open 24/7", "+880 1700-112233");
        p1.addMedicineStock("Napa Extra");
        p1.addMedicineStock("Seclo 20mg");

        Pharmacy p2 = new Pharmacy(2, "Tamanna Pharmacy - Uttara", "Uttara",
                "Plot 24, Sector 7, Uttara, Dhaka", "DGDA-2026-5519", 23.8759, 90.3795, "8:00 AM - 12:00 AM", "+880 1800-445566");
        p2.addMedicineStock("Napa Extra");
        p2.addMedicineStock("Monas 10mg");

        Pharmacy p3 = new Pharmacy(3, "Savar Model Pharmacy", "Ashulia / Savar",
                "Bypass Road, Ashulia, Savar, Dhaka", "DGDA-2026-9910", 23.8984, 90.3215, "Open 24/7", "+880 1900-778899");
        p3.addMedicineStock("Seclo 20mg");
        p3.addMedicineStock("Sergel 20mg");

        institutions.add(p1);
        institutions.add(p2);
        institutions.add(p3);

        // Seed Medicines
        medicines.add(new Medicine(1, "Napa Extra", "Paracetamol + Caffeine", "Beximco Pharmaceuticals", "Tablet", "Analgesic", 2.50));
        medicines.add(new Medicine(2, "Seclo 20mg", "Omeprazole", "Square Pharmaceuticals", "Capsule", "Gastric", 6.00));
        medicines.add(new Medicine(3, "Monas 10mg", "Montelukast", "ACME Laboratories", "Tablet", "Respiratory", 16.00));

        // Seed Diagnostic Tests
        diagnosticTests.add(new DiagnosticTest(1, "Popular Diagnostic Centre", "Complete Blood Count (CBC)", "Pathology", 500.0, "8:00 AM - 10:00 PM"));
        diagnosticTests.add(new DiagnosticTest(2, "Ibn Sina Diagnostic", "Chest X-Ray Digital", "Radiology", 650.0, "24/7"));
    }

    // Haversine Formula for GPS distance in km
    public double calculateDistanceKm(double lat1, double lon1, double lat2, double lon2) {
        final int R = 6371;
        double latDistance = Math.toRadians(lat2 - lat1);
        double lonDistance = Math.toRadians(lon2 - lon1);
        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(lonDistance / 2) * Math.sin(lonDistance / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }

    public String getPharmaciesJson(Double userLat, Double userLng) {
        List<Pharmacy> pharmacies = institutions.stream()
                .filter(e -> e instanceof Pharmacy)
                .map(e -> (Pharmacy) e)
                .collect(Collectors.toList());

        if (userLat != null && userLng != null) {
            pharmacies.sort(Comparator.comparingDouble(
                    p -> calculateDistanceKm(userLat, userLng, p.getLatitude(), p.getLongitude())));
        }

        return "[" + pharmacies.stream().map(Pharmacy::toJson).collect(Collectors.joining(",")) + "]";
    }

    public String getMedicinesJson() {
        return "[" + medicines.stream().map(Medicine::toJson).collect(Collectors.joining(",")) + "]";
    }

    public Medicine addMedicine(String brand, String generic, String company, String form, String category, double price) {
        Medicine med = new Medicine(medicines.size() + 1, brand, generic, company, form, category, price);
        medicines.add(med);
        return med;
    }

    public String getTestsJson() {
        return "[" + diagnosticTests.stream().map(DiagnosticTest::toJson).collect(Collectors.joining(",")) + "]";
    }

    public DiagnosticTest addDiagnosticTest(String inst, String name, String dept, double fee, String time) {
        DiagnosticTest test = new DiagnosticTest(diagnosticTests.size() + 1, inst, name, dept, fee, time);
        diagnosticTests.add(test);
        return test;
    }
}