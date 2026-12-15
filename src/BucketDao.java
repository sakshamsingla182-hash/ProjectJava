package voyageverse;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** Trip bucket (items with plan_id NULL) and saved trip plans. */
public class BucketDao {

    /**
     * Adds an item to the user's bucket.
     * If it is already there: increaseIfExists = true adds to the quantity,
     * false leaves it untouched. Returns true when something changed.
     */
    public boolean add(int userId, TripItem item, int qty, boolean increaseIfExists) throws VoyageException {
        String find = "SELECT bucket_id FROM bucket WHERE user_id = ? AND plan_id IS NULL AND item_type = ? AND item_id = ?";
        String update = "UPDATE bucket SET quantity = quantity + ? WHERE bucket_id = ?";
        String insert = "INSERT INTO bucket (user_id, city_id, item_type, item_id, item_name, unit_price, quantity) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection con = Db.getConnection()) {
            int existingId = -1;
            try (PreparedStatement ps = con.prepareStatement(find)) {
                ps.setInt(1, userId);
                ps.setString(2, item.getType());
                ps.setInt(3, item.getId());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        existingId = rs.getInt("bucket_id");
                    }
                }
            }
            if (existingId != -1) {
                if (!increaseIfExists) {
                    return false;
                }
                try (PreparedStatement ps = con.prepareStatement(update)) {
                    ps.setInt(1, qty);
                    ps.setInt(2, existingId);
                    ps.executeUpdate();
                }
                return true;
            }
            try (PreparedStatement ps = con.prepareStatement(insert)) {
                ps.setInt(1, userId);
                ps.setInt(2, item.getCityId());
                ps.setString(3, item.getType());
                ps.setInt(4, item.getId());
                ps.setString(5, item.getName());
                ps.setDouble(6, item.getPrice());
                ps.setInt(7, qty);
                ps.executeUpdate();
            }
            return true;
        } catch (SQLException e) {
            throw new VoyageException("Could not add to bucket: " + e.getMessage(), e);
        }
    }

    public List<BucketItem> list(int userId) throws VoyageException {
        String sql = "SELECT b.bucket_id, c.city_name, b.item_type, b.item_name, b.unit_price, b.quantity "
                + "FROM bucket b JOIN cities c ON b.city_id = c.city_id "
                + "WHERE b.user_id = ? AND b.plan_id IS NULL ORDER BY b.bucket_id";
        List<BucketItem> list = new ArrayList<>();
        try (Connection con = Db.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapItem(rs));
                }
            }
        } catch (SQLException e) {
            throw new VoyageException("Could not load bucket: " + e.getMessage(), e);
        }
        return list;
    }

    public void remove(int userId, int bucketId) throws VoyageException {
        String sql = "DELETE FROM bucket WHERE bucket_id = ? AND user_id = ? AND plan_id IS NULL";
        try (Connection con = Db.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, bucketId);
            ps.setInt(2, userId);
            if (ps.executeUpdate() == 0) {
                throw new VoyageException("Item not found in your bucket.");
            }
        } catch (SQLException e) {
            throw new VoyageException("Could not remove item: " + e.getMessage(), e);
        }
    }

    /** Turns the current bucket into a saved trip plan (one transaction). Returns the new plan id. */
    public int savePlan(int userId, String planName) throws VoyageException {
        Connection con = null;
        try {
            con = Db.getConnection();
            con.setAutoCommit(false);
            int count = 0;
            double total = 0;
            String sum = "SELECT COUNT(*) AS n, COALESCE(SUM(unit_price * quantity), 0) AS t "
                    + "FROM bucket WHERE user_id = ? AND plan_id IS NULL";
            try (PreparedStatement ps = con.prepareStatement(sum)) {
                ps.setInt(1, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    count = rs.getInt("n");
                    total = rs.getDouble("t");
                }
            }
            if (count == 0) {
                throw new VoyageException("Your bucket is empty. Add something first.");
            }
            int planId = 0;
            try (PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO trip_plans (user_id, plan_name, total_cost) VALUES (?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, userId);
                ps.setString(2, planName);
                ps.setDouble(3, total);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    keys.next();
                    planId = keys.getInt(1);
                }
            }
            try (PreparedStatement ps = con.prepareStatement(
                    "UPDATE bucket SET plan_id = ? WHERE user_id = ? AND plan_id IS NULL")) {
                ps.setInt(1, planId);
                ps.setInt(2, userId);
                ps.executeUpdate();
            }
            con.commit();
            return planId;
        } catch (SQLException e) {
            rollbackQuietly(con);
            throw new VoyageException("Could not save trip plan: " + e.getMessage(), e);
        } catch (VoyageException e) {
            rollbackQuietly(con);
            throw e;
        } finally {
            closeQuietly(con);
        }
    }

    public List<TripPlan> listPlans(int userId) throws VoyageException {
        List<TripPlan> plans = new ArrayList<>();
        String planSql = "SELECT plan_id, plan_name, total_cost, created_at FROM trip_plans "
                + "WHERE user_id = ? ORDER BY plan_id DESC";
        String itemSql = "SELECT b.bucket_id, c.city_name, b.item_type, b.item_name, b.unit_price, b.quantity "
                + "FROM bucket b JOIN cities c ON b.city_id = c.city_id WHERE b.plan_id = ? ORDER BY b.bucket_id";
        try (Connection con = Db.getConnection();
             PreparedStatement ps = con.prepareStatement(planSql);
             PreparedStatement itemPs = con.prepareStatement(itemSql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int planId = rs.getInt("plan_id");
                    List<BucketItem> items = new ArrayList<>();
                    itemPs.setInt(1, planId);
                    try (ResultSet irs = itemPs.executeQuery()) {
                        while (irs.next()) {
                            items.add(mapItem(irs));
                        }
                    }
                    plans.add(new TripPlan(planId, rs.getString("plan_name"), rs.getString("created_at"),
                            rs.getDouble("total_cost"), items));
                }
            }
        } catch (SQLException e) {
            throw new VoyageException("Could not load trip plans: " + e.getMessage(), e);
        }
        return plans;
    }

    private BucketItem mapItem(ResultSet rs) throws SQLException {
        return new BucketItem(rs.getInt("bucket_id"), rs.getString("city_name"), rs.getString("item_type"),
                rs.getString("item_name"), rs.getDouble("unit_price"), rs.getInt("quantity"));
    }

    private void rollbackQuietly(Connection con) {
        try {
            if (con != null) {
                con.rollback();
            }
        } catch (SQLException ignored) {
            // nothing more we can do
        }
    }

    private void closeQuietly(Connection con) {
        try {
            if (con != null) {
                con.close();
            }
        } catch (SQLException ignored) {
            // nothing more we can do
        }
    }
}