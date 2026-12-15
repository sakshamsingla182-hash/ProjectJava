package voyageverse;

import java.util.List;

public class TripPlan {
    private final int id;
    private final String name;
    private final String createdAt;
    private final double total;
    private final List<BucketItem> items;

    public TripPlan(int id, String name, String createdAt, double total, List<BucketItem> items) {
        this.id = id;
        this.name = name;
        this.createdAt = createdAt;
        this.total = total;
        this.items = items;
    }


    public int getId() { return id; }
    public String getName() { return name; }
    public String getCreatedAt() { return createdAt; }
    public double getTotal() { return total; }
    public List<BucketItem> getItems() { return items; }
}