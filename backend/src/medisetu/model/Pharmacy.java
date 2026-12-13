package medisetu.model;

import java.util.ArrayList;
import java.util.List;

public class Pharmacy extends HealthcareEntity {
    private String operatingHours;
    private String phone;
    private List<String> availableMedicines;

    public Pharmacy(int id, String name, String area, String address, String licenseNumber,
                    double latitude, double longitude, String operatingHours, String phone) {
        super(id, name, area, address, licenseNumber, latitude, longitude);
        this.operatingHours = operatingHours;
        this.phone = phone;
        this.availableMedicines = new ArrayList<>();
    }

    public void addMedicineStock(String medicineName) {
        if (medicineName != null && !medicineName.isBlank() && !availableMedicines.contains(medicineName)) {
            availableMedicines.add(medicineName);
        }
    }

    public List<String> getAvailableMedicines() {
        return availableMedicines;
    }

    @Override
    public String getEntityType() {
        return "PHARMACY";
    }

    @Override
    public String toJson() {
        return String.format(
            "{\"id\":%d,\"type\":\"%s\",\"name\":\"%s\",\"area\":\"%s\",\"address\":\"%s\",\"license\":\"%s\",\"lat\":%.4f,\"lng\":%.4f,\"hours\":\"%s\",\"phone\":\"%s\"}",
            getId(), getEntityType(), getName(), getArea(), getAddress(), getLicenseNumber(),
            getLatitude(), getLongitude(), operatingHours, phone
        );
    }
}