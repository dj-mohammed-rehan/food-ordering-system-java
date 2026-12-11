import java.util.ArrayList;
import java.util.List;

/** MODULE 3: doubly linked list of finished orders, walkable forwards and backwards. */
public class DeliveredHistory {

    private HistoryNode head;
    private HistoryNode tail;

    public void clear() {
        head = null;
        tail = null;
    }

    public boolean isEmpty() {
        return head == null;
    }

    public void append(Order ord, String event) {
        HistoryNode node = new HistoryNode(ord, event == null ? ord.status : event);
        node.prev = tail;
        if (tail != null) tail.next = node;
        else head = node;
        tail = node;
    }

    public List<HistoryNode> forward() {
        List<HistoryNode> out = new ArrayList<HistoryNode>();
        for (HistoryNode n = head; n != null; n = n.next) out.add(n);
        return out;
    }

    public List<HistoryNode> reverse() {
        List<HistoryNode> out = new ArrayList<HistoryNode>();
        for (HistoryNode n = tail; n != null; n = n.prev) out.add(n);
        return out;
    }
}
