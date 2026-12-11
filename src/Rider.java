/** MODULE 5: a delivery partner in the fleet. */
public class Rider {
    public int agentId;
    public String name;
    public int currentZone;
    public boolean available;
    public int completedDeliveries;
    public int activeOrderId;      // -1 = idle

    public Rider(int agentId, String name, int currentZone) {
        this.agentId = agentId;
        this.name = name;
        this.currentZone = currentZone;
        this.available = true;
        this.completedDeliveries = 0;
        this.activeOrderId = -1;
    }
}
