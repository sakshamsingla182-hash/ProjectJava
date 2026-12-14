package voyageverse;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** Read-only queries for states, cities, destinations, hotels and vehicles. */
public class PlaceDao {

    public List<State> getStates() throws VoyageException {
        List<State> list = new ArrayList<>();
        String sql = "SELECT state_id, state_name FROM states ORDER BY state_name";
        try (Connection con = Db.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new State(rs.getInt("state_id"), rs.getString("state_name")));
            }
        } catch (SQLException e) {
            throw new VoyageException("Could not load states: " + e.getMessage(), e);
        }
        return list;
    }

    public List<City> getCities() throws VoyageException {
        List<City> list = new ArrayList<>();
        String sql = "SELECT c.city_id, c.city_name, s.state_id, s.state_name "
                + "FROM cities c JOIN states s ON c.state_id = s.state_id";
        try (Connection con = Db.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new City(rs.getInt("city_id"), rs.getInt("state_id"),
                        rs.getString("state_name"), rs.getString("city_name")));
            }
        } catch (SQLException e) {
            throw new VoyageException("Could not load cities: " + e.getMessage(), e);
        }
        return list;
    }

    public City getCity(int cityId) throws VoyageException {
        String sql = "SELECT c.city_id, c.city_name, s.state_id, s.state_name "
                + "FROM cities c JOIN states s ON c.state_id = s.state_id WHERE c.city_id = ?";
        try (Connection con = Db.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, cityId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new City(rs.getInt("city_id"), rs.getInt("state_id"),
                            rs.getString("state_name"), rs.getString("city_name"));
                }
            }
        } catch (SQLException e) {
            throw new VoyageException("Could not load city: " + e.getMessage(), e);
        }
        throw new VoyageException("City not found.");
    }

    public List<Destination> getDestinations(int cityId) throws VoyageException {
        List<Destination> list = new ArrayList<>();
        String sql = "SELECT dest_id, city_id, dest_name, category, price FROM destinations WHERE city_id = ?";
        try (Connection con = Db.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, cityId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Destination(rs.getInt("dest_id"), rs.getInt("city_id"),
                            rs.getString("dest_name"), rs.getString("category"), rs.getDouble("price")));
                }
            }
        } catch (SQLException e) {
            throw new VoyageException("Could not load destinations: " + e.getMessage(), e);
        }
        return list;
    }

    public List<Hotel> getHotels(int cityId) throws VoyageException {
        List<Hotel> list = new ArrayList<>();
        String sql = "SELECT hotel_id, city_id, hotel_name, stars, price_per_night FROM hotels WHERE city_id = ?";
        try (Connection con = Db.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, cityId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Hotel(rs.getInt("hotel_id"), rs.getInt("city_id"),
                            rs.getString("hotel_name"), rs.getInt("stars"), rs.getDouble("price_per_night")));
                }
            }
        } catch (SQLException e) {
            throw new VoyageException("Could not load hotels: " + e.getMessage(), e);
        }
        return list;
    }

    /** vehicleType = "CAR", "BIKE", or null/empty for all vehicles of the city. */
    public List<Vehicle> getVehicles(int cityId, String vehicleType) throws VoyageException {
        List<Vehicle> list = new ArrayList<>();
        boolean filter = vehicleType != null && !vehicleType.isEmpty();
        String sql = "SELECT vehicle_id, city_id, vehicle_name, vehicle_type, price_per_day "
                + "FROM vehicles WHERE city_id = ?" + (filter ? " AND vehicle_type = ?" : "");
        try (Connection con = Db.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, cityId);
            if (filter) {
                ps.setString(2, vehicleType);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Vehicle(rs.getInt("vehicle_id"), rs.getInt("city_id"),
                            rs.getString("vehicle_name"), rs.getString("vehicle_type"),
                            rs.getDouble("price_per_day")));
                }
            }
        } catch (SQLException e) {
            throw new VoyageException("Could not load vehicles: " + e.getMessage(), e);
        }
        return list;
    }

    /** Finds one destination / hotel / vehicle by its type and id. */
    public TripItem findItem(String type, int itemId) throws VoyageException {
        String sql;
        if ("DESTINATION".equals(type)) {
            sql = "SELECT dest_id, city_id, dest_name, category, price FROM destinations WHERE dest_id = ?";
        } else if ("HOTEL".equals(type)) {
            sql = "SELECT hotel_id, city_id, hotel_name, stars, price_per_night FROM hotels WHERE hotel_id = ?";
        } else if ("VEHICLE".equals(type)) {
            sql = "SELECT vehicle_id, city_id, vehicle_name, vehicle_type, price_per_day FROM vehicles WHERE vehicle_id = ?";
        } else {
            throw new VoyageException("Unknown item type.");
        }
        try (Connection con = Db.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, itemId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    if ("DESTINATION".equals(type)) {
                        return new Destination(rs.getInt(1), rs.getInt(2), rs.getString(3), rs.getString(4), rs.getDouble(5));
                    } else if ("HOTEL".equals(type)) {
                        return new Hotel(rs.getInt(1), rs.getInt(2), rs.getString(3), rs.getInt(4), rs.getDouble(5));
                    }
                    return new Vehicle(rs.getInt(1), rs.getInt(2), rs.getString(3), rs.getString(4), rs.getDouble(5));
                }
            }
        } catch (SQLException e) {
            throw new VoyageException("Could not load item: " + e.getMessage(), e);
        }
        throw new VoyageException("Item not found.");
    }
}