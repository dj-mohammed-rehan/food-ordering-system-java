/** MODULE 2: one node of the LIFO stack that remembers cart actions for undo. */
public class UndoNode {
    public int itemId;
    public String name;
    public int quantity;
    public UndoNode next;

    public UndoNode(int itemId, String name, int quantity) {
        this.itemId = itemId;
        this.name = name;
        this.quantity = quantity;
    }
}
