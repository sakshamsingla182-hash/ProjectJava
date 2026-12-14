package voyageverse;

public class Destination extends TripItem {
    private final String category;

    public Destination(int id, int cityId, String name, String category, double price) {
        super(id, cityId, name, price);
        this.category = category;
    }

    public String getType() { return "DESTINATION"; }


    public String getCategory() { return category; }
}
