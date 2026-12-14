package voyageverse;

/** Abstract parent of Destination, Hotel and Vehicle. */
public abstract class TripItem implements Bookable {
    protected final int id;
    protected final int cityId;
    protected final String name;
    protected final double price;

    protected TripItem(int id, int cityId, String name, double price) {
        this.id = id;
        this.cityId = cityId;
        this.name = name;
        this.price = price;
    }

    public int getId() { return id; }
    public int getCityId() { return cityId; }
    public String getName() { return name; }
    public double getPrice() { return price; }
    public int getRating() { return 0; }
}
