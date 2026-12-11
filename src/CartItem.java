/** MODULE 3: one node of the singly linked list that is the customer cart. */
public class CartItem {
    public int itemId;
    public String name;
    public int quantity;
    public double unitPrice;
    public CartItem next;

    public CartItem(int itemId, String name, int quantity, double unitPrice) {
        this.itemId = itemId;
        this.name = name;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
    }
}
