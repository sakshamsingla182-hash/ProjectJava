package voyageverse;

public class City {
    private final int id;
    private final int stateId;
    private final String stateName;
    private final String name;

    public City(int id, int stateId, String stateName, String name) {
        this.id = id;
        this.stateId = stateId;
        this.stateName = stateName;
        this.name = name;
    }

    public int getId() { return id; }
    public int getStateId() { return stateId; }
    public String getStateName() { return stateName; }
    public String getName() { return name; }

}
