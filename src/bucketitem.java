package voyageverse;

public class BucketItem {
    private final int id;
    private final String cityName;
    private final String type;
    private final String name;
    private final double unitPrice;
    private final int quantity;

    public BucketItem(int id, String cityName, String type, String name, double unitPrice, int quantity) {
        this.id = id;
        this.cityName = cityName;
        this.type = type;
        this.name = name;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
    }

    public double getTotal() {
        return unitPrice * quantity;
    }


    public int getId() { return id; }
    public String getCityName() { return cityName; }
    public String getType() { return type; }
    public String getName() { return name; }
    public double getUnitPrice() { return unitPrice; }
    public int getQuantity() { return quantity; }
}