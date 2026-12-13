package medisetu.model;

public class DiagnosticTest {
    private int id;
    private String institutionName;
    private String testName;
    private String department;
    private double feeBdt;
    private String availableTime;

    public DiagnosticTest(int id, String institutionName, String testName,
                          String department, double feeBdt, String availableTime) {
        this.id = id;
        this.institutionName = institutionName;
        this.testName = testName;
        this.department = department;
        setFeeBdt(feeBdt);
        this.availableTime = availableTime;
    }

    public void setFeeBdt(double feeBdt) {
        if (feeBdt >= 0) {
            this.feeBdt = feeBdt;
        }
    }

    public void setAvailableTime(String availableTime) {
        if (availableTime != null && !availableTime.isBlank()) {
            this.availableTime = availableTime;
        }
    }

    public String toJson() {
        return String.format(
            "{\"id\":%d,\"institution\":\"%s\",\"testName\":\"%s\",\"department\":\"%s\",\"fee\":%.2f,\"availableTime\":\"%s\"}",
            id, institutionName, testName, department, feeBdt, availableTime
        );
    }
}