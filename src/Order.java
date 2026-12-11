/** MODULE 3 & 5: a placed order. It lives in the min-heap, the hash table and the history DLL. */
public class Order {
    public int orderId;
    public String customerName = "";
    public String deliveryAddress = "";
    public int destZone;
    public boolean isVip;
    public int priorityScore;
    public double totalAmount;
    public int assignedAgentId = -1;
    public String assignedAgentName = "Unassigned";
    public int deliveryDistKm;
    public String status = "QUEUED";      // QUEUED, OUT_FOR_DELIVERY, DELIVERED, CANCELLED
    public String cancelledBy = "";        // "customer", "admin" or empty
    public int rejectionCount;             // times a rider sent this order back
    public String lastRejectedBy = "";
    public int lastRejectedAgentId = -1;
    public boolean accepted;               // console rider confirm step (pickup accepted)
    public CartItem itemsHead;             // deep copy of the ordered items (SLL)
}
