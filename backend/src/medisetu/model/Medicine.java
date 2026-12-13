package medisetu.model;

public class Medicine {
    private int id;
    private String brandName;
    private String genericName;
    private String companyName;
    private String dosageForm;
    private String category;
    private double pricePerUnit;

    public Medicine(int id, String brandName, String genericName, String companyName,
                    String dosageForm, String category, double pricePerUnit) {
        this.id = id;
        this.brandName = brandName;
        this.genericName = genericName;
        this.companyName = companyName;
        this.dosageForm = dosageForm;
        this.category = category;
        setPricePerUnit(pricePerUnit);
    }

    public int getId() { return id; }
    public String getBrandName() { return brandName; }
    public String getGenericName() { return genericName; }
    public String getCompanyName() { return companyName; }
    public String getDosageForm() { return dosageForm; }
    public String getCategory() { return category; }
    public double getPricePerUnit() { return pricePerUnit; }

    public void setPricePerUnit(double pricePerUnit) {
        if (pricePerUnit > 0) {
            this.pricePerUnit = pricePerUnit;
        }
    }

    public String toJson() {
        return String.format(
            "{\"id\":%d,\"brandName\":\"%s\",\"generic\":\"%s\",\"company\":\"%s\",\"dosageForm\":\"%s\",\"category\":\"%s\",\"price\":%.2f}",
            id, brandName, genericName, companyName, dosageForm, category, pricePerUnit
        );
    }
}