package voyageverse;

/** Interface (abstraction) for everything a user can put in the trip bucket. */
public interface Bookable {
    int getId();
    String getName();
    double getPrice();
    String getType();   // DESTINATION, HOTEL or VEHICLE
    int getRating();    // hotel stars, 0 for the others
}
