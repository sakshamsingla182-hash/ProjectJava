package voyageverse;

public class Vehicle extends TripItem {
    private final String vehicleType; // CAR or BIKE

    public Vehicle(int id, int cityId, String name, String vehicleType, double pricePerDay) {
        super(id, cityId, name, pricePerDay);
        this.vehicleType = vehicleType;
    }

    public String getType() { return "VEHICLE"; }
    public String getVehicleType() { return vehicleType; }

}