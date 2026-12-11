/** MODULE 3: one node of the doubly linked list of finished orders. */
public class HistoryNode {
    public Order orderData;
    public String event;      // "DELIVERED", "CANCELLED" or "REJECTED"
    public HistoryNode prev;
    public HistoryNode next;

    public HistoryNode(Order orderData, String event) {
        this.orderData = orderData;
        this.event = event;
    }
}
