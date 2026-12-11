/** MODULE 2 & 3: customer cart as a singly linked list, undo as a LIFO stack. */
public class Cart {

    public CartItem head;
    private UndoNode undoTop;

    public void clear() {
        head = null;
        undoTop = null;
    }

    public boolean isEmpty() {
        return head == null;
    }

    public boolean canUndo() {
        return undoTop != null;
    }

    private void pushUndo(int itemId, String name, int qty) {
        UndoNode node = new UndoNode(itemId, name, qty);
        node.next = undoTop;
        undoTop = node;
    }

    public void clearUndo() {
        undoTop = null;
    }

    public void addLine(int itemId, String name, int qty, double unitPrice) {
        CartItem line = new CartItem(itemId, name, qty, unitPrice);
        if (head == null) {
            head = line;
        } else {
            CartItem tail = head;
            while (tail.next != null) tail = tail.next;
            tail.next = line;
        }
    }

    /** Pushes the quantity change onto the undo stack (used by every add). */
    public void remember(int itemId, String name, int qty) {
        pushUndo(itemId, name, qty);
    }

    public CartItem find(int itemId) {
        for (CartItem c = head; c != null; c = c.next) {
            if (c.itemId == itemId) return c;
        }
        return null;
    }

    /** Stack pop: reverse the last add. Returns the popped action, or null when empty. */
    public UndoNode undoLast() {
        if (undoTop == null) return null;
        UndoNode action = undoTop;
        undoTop = undoTop.next;

        CartItem prev = null;
        CartItem curr = head;
        while (curr != null) {
            if (curr.itemId == action.itemId) {
                curr.quantity -= action.quantity;
                if (curr.quantity <= 0) {
                    if (prev == null) head = curr.next;
                    else prev.next = curr.next;
                }
                break;
            }
            prev = curr;
            curr = curr.next;
        }
        return action;
    }

    public double subtotal() {
        double total = 0;
        for (CartItem c = head; c != null; c = c.next) total += c.quantity * c.unitPrice;
        return total;
    }

    public int totalCount() {
        int n = 0;
        for (CartItem c = head; c != null; c = c.next) n += c.quantity;
        return n;
    }

    /** Hands the whole list to an order and empties the cart. */
    public CartItem detach() {
        CartItem h = head;
        head = null;
        undoTop = null;
        return h;
    }
}
