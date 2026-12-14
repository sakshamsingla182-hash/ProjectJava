package voyageverse;

public class Hotel extends TripItem {
    private final int stars;

    public Hotel(int id, int cityId, String name, int stars, double pricePerNight) {
        super(id, cityId, name, pricePerNight);
        this.stars = stars;
    }

    public String getType() { return "HOTEL"; }

    @Override
    public int getRating() { return stars; }

}
