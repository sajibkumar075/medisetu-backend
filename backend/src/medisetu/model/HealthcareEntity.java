package medisetu.model;

public abstract class HealthcareEntity {
    private int id;
    private String name;
    private String area;
    private String address;
    private String licenseNumber;
    private double latitude;
    private double longitude;

    public HealthcareEntity(int id, String name, String area, String address, String licenseNumber, double latitude, double longitude) {
        this.id = id;
        this.name = name;
        this.area = area;
        this.address = address;
        this.licenseNumber = licenseNumber;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public abstract String getEntityType();
    public abstract String toJson();

    public int getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getArea() { return area; }
    public String getAddress() { return address; }
    public String getLicenseNumber() { return licenseNumber; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
}