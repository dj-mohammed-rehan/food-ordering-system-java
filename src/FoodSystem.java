import java.util.ArrayList;
import java.util.List;

/**
 * The whole system state and every operation, shared by the console app
 * (FoodOrderingSystem) and the web app (FoodOrderingServer) so both use exactly
 * the same data structures.
 *
 *   MenuCatalog      BST            menu catalog
 *   Cart             SLL + stack    cart lines + undo
 *   OrderHeap        min-heap       pending orders (express VIP first)
 *   OrderTable       hash table     order lookup by ID (linear probing)
 *   DeliveredHistory DLL            delivered / cancelled / rejected history
 *   CityGraph        graph          zone distances, Dijkstra for dispatch
 */
public class FoodSystem {

    public static final int MAX_ZONES = 6;
    public static final int MAX_AGENTS = 5;
    public static final int HASH_SIZE = 23;
    public static final int INF = 9999;

    public final MenuCatalog menu = new MenuCatalog();
    public final Cart cart = new Cart();
    public final OrderHeap queue = new OrderHeap();
    public final OrderTable table = new OrderTable();
    public final DeliveredHistory history = new DeliveredHistory();
    public final Rider[] riders = new Rider[MAX_AGENTS];

    public int nextOrderSeq = 1001;
    public int arrivalCounter = 1;

    /** Small result object so callers get a message plus the order in one go. */
    public static class Res {
        public final boolean ok;
        public final String message;
        public final Order order;

        public Res(boolean ok, String message, Order order) {
            this.ok = ok;
            this.message = message;
            this.order = order;
        }
    }

    /* ==================================================================
     * SYSTEM INITIALISATION & RESET
     * ================================================================== */
    public void reset() {
        menu.clear();
        cart.clear();
        queue.clear();
        table.clear();
        history.clear();

        nextOrderSeq = 1001;
        arrivalCounter = 1;

        // Balanced insertion order keeps the BST shallow.
        menu.insert(104, "Masala Dosa", "South Indian", 70.00);
        menu.insert(102, "Idli Vada Combo", "South Indian", 55.00);
        menu.insert(101, "Filter Coffee", "Beverages", 30.00);
        menu.insert(103, "Rava Upma", "South Indian", 45.00);
        menu.insert(106, "Paneer Butter Masala", "North Indian", 180.00);
        menu.insert(105, "Veg Biryani", "Main Course", 150.00);
        menu.insert(107, "Belagavi Kunda", "Desserts", 95.00);

        riders[0] = new Rider(201, "Ramesh Patil", 1);      // 2 km from hub
        riders[1] = new Rider(202, "Suresh Kulkarni", 2);   // 4 km from hub
        riders[2] = new Rider(203, "Kiran Joshi", 3);       // 6 km from hub
        riders[3] = new Rider(204, "Anand Desai", 5);       // 5 km from hub
        riders[4] = new Rider(205, "Mahesh Hegde", 4);      // 6 km from hub
    }

    /* ==================================================================
     * MENU (BST)
     * ================================================================== */
    public List<MenuItem> menuItems() {
        return menu.inorder();
    }

    public MenuItem menuItem(int id) {
        return menu.search(id);
    }

    /* ==================================================================
     * CART (SLL + undo stack)
     * ================================================================== */
    public Res addToCart(int itemId, int qty) {
        MenuItem item = menu.search(itemId);
        if (item == null) {
            return new Res(false, "Item ID " + itemId + " not found in catalog.", null);
        }
        if (qty <= 0) {
            return new Res(false, "Quantity must be greater than zero.", null);
        }

        CartItem existing = cart.find(itemId);
        if (existing != null) {
            existing.quantity += qty;
            cart.remember(itemId, item.name, qty);
            return new Res(true, "Added " + item.name + " to cart.", null);
        }

        cart.addLine(itemId, item.name, qty, item.price);
        cart.remember(itemId, item.name, qty);
        return new Res(true, "Added " + item.name + " to cart.", null);
    }

    public Res undoCart() {
        UndoNode action = cart.undoLast();
        if (action == null) {
            return new Res(false, "Undo stack is empty.", null);
        }
        return new Res(true, "Removed " + action.quantity + " x " + action.name + " from cart.", null);
    }

    /* ==================================================================
     * ORDERS
     * ================================================================== */
    public Order findOrder(int orderId) {
        return table.search(orderId, null);
    }

    public Order findOrder(int orderId, int[] probesOut) {
        return table.search(orderId, probesOut);
    }

    /**
     * Turn the cart into an order: move the items across, price it, then push it into
     * the min-heap (priority) and index it in the hash table (lookup by ID).
     */
    public Res placeOrder(String customerName, String address, boolean isVip) {
        if (cart.isEmpty()) {
            return new Res(false, "Cart is empty. Add at least one item before placing an order.", null);
        }
        if (customerName == null || customerName.isEmpty()) {
            return new Res(false, "Please enter your full name.", null);
        }
        if (address == null || address.isEmpty()) {
            return new Res(false, "Please enter your delivery street address.", null);
        }

        Order ord = new Order();
        ord.orderId = nextOrderSeq++;
        ord.customerName = customerName;
        ord.deliveryAddress = address;
        ord.destZone = CityGraph.resolveZone(address);
        ord.isVip = isVip;
        ord.priorityScore = (isVip ? 100 : 1000) + (arrivalCounter++);
        ord.assignedAgentId = -1;
        ord.assignedAgentName = "Unassigned";
        ord.deliveryDistKm = 0;
        ord.status = "QUEUED";

        double total = cart.subtotal();
        if (isVip) total += 30.00;   // express handling fee
        ord.totalAmount = total;

        if (!queue.enqueue(ord)) {
            return new Res(false, "Order queue is full.", null);
        }
        if (!table.insert(ord)) {
            queue.remove(ord);
            return new Res(false, "Order storage limit reached in current session. Please reset.", null);
        }

        ord.itemsHead = cart.detach();   // cart list now belongs to the order
        return new Res(true, "Order #" + ord.orderId + " placed.", ord);
    }

    /** Closest available rider to the hub, optionally skipping one rider id (-1 skips nobody). */
    private int pickBestAvailableAgent(int skipAgentId) {
        int[] hub = CityGraph.distancesFrom(0);
        int best = -1;
        int minPickup = INF;
        for (int i = 0; i < MAX_AGENTS; i++) {
            if (!riders[i].available) continue;
            if (skipAgentId != -1 && riders[i].agentId == skipAgentId) continue;
            int d = hub[riders[i].currentZone];
            if (d < minPickup
                    || (d == minPickup && best != -1
                        && riders[i].completedDeliveries < riders[best].completedDeliveries)) {
                minPickup = d;
                best = i;
            }
        }
        return best;
    }

    /**
     * Stage 1: pop the highest priority order off the min-heap and give it to the
     * available rider closest to the kitchen hub (Dijkstra distances).
     * A rider who just rejected the order at the front is skipped when possible.
     */
    public Res dispatchOrder() {
        if (queue.isEmpty()) {
            return new Res(false, "No pending orders in the dispatch queue.", null);
        }

        int[] hub = CityGraph.distancesFrom(0);

        int skipId = queue.peek().lastRejectedAgentId;
        int best = pickBestAvailableAgent(skipId);
        if (best == -1 && skipId != -1) best = pickBestAvailableAgent(-1);

        if (best == -1) {
            return new Res(false, "All riders are currently out on delivery.", null);
        }

        int minPickup = hub[riders[best].currentZone];
        Order ord = queue.dequeue();
        Rider ag = riders[best];

        int totalKm = minPickup + hub[ord.destZone];
        ord.assignedAgentId = ag.agentId;
        ord.assignedAgentName = ag.name;
        ord.deliveryDistKm = totalKm;
        ord.status = "OUT_FOR_DELIVERY";
        ord.accepted = false;

        ag.available = false;
        ag.activeOrderId = ord.orderId;

        return new Res(true, "Order #" + ord.orderId + " dispatched to " + ag.name
                + " (" + totalKm + " km route).", ord);
    }

    /** Rider confirms the trip handed to them (console step; the web version assigns and moves on). */
    public Res acceptOrder(int orderId) {
        Order ord = findOrder(orderId);
        if (ord == null) return new Res(false, "Order #" + orderId + " not found.", null);
        if (!"OUT_FOR_DELIVERY".equals(ord.status)) {
            return new Res(false, "Order #" + orderId + " is not with a delivery partner, so there is nothing to accept.", null);
        }
        if (ord.accepted) {
            return new Res(false, "Order #" + orderId + " has already been accepted by " + ord.assignedAgentName + ".", null);
        }
        ord.accepted = true;
        return new Res(true, "Order #" + orderId + " accepted by " + ord.assignedAgentName
                + " (" + ord.deliveryDistKm + " km route to " + CityGraph.ZONE_NAMES[ord.destZone] + ").", ord);
    }

    /** Stage 2: rider confirms delivery. The rider becomes free at the destination zone. */
    public Res deliverOrder(int orderId) {
        Order ord = findOrder(orderId);
        if (ord == null) return new Res(false, "Order #" + orderId + " not found.", null);
        if (!"OUT_FOR_DELIVERY".equals(ord.status)) {
            return new Res(false, "Order #" + orderId + " is not currently out for delivery.", null);
        }

        Rider ag = null;
        for (int i = 0; i < MAX_AGENTS; i++) {
            if (riders[i].agentId == ord.assignedAgentId) {
                ag = riders[i];
                break;
            }
        }

        ord.status = "DELIVERED";
        if (ag != null) {
            ag.currentZone = ord.destZone;
            ag.available = true;
            ag.activeOrderId = -1;
            ag.completedDeliveries++;
        }
        history.append(ord, "DELIVERED");

        return new Res(true, "Order #" + ord.orderId + " marked delivered by " + ord.assignedAgentName + ".", ord);
    }

    /**
     * Cancel a placed order while it is still pending in the min-heap.
     * The order is removed with a real reheapify, marked CANCELLED in the hash table
     * and appended to the history DLL.
     */
    public Res cancelOrder(int orderId, String cancelledBy) {
        Order ord = findOrder(orderId);
        if (ord == null) return new Res(false, "Order #" + orderId + " not found.", null);
        if ("CANCELLED".equals(ord.status)) return new Res(false, "Order #" + orderId + " is already cancelled.", null);
        if ("DELIVERED".equals(ord.status)) return new Res(false, "Order #" + orderId + " is already delivered and cannot be cancelled.", null);
        if ("OUT_FOR_DELIVERY".equals(ord.status)) {
            return new Res(false, "Order #" + orderId + " is already with a delivery partner and can no longer be cancelled.", null);
        }
        if (!"QUEUED".equals(ord.status)) {
            return new Res(false, "Order #" + orderId + " cannot be cancelled in its current state.", null);
        }
        if (!queue.remove(ord)) {
            return new Res(false, "Order #" + orderId + " is not in the pending queue.", null);
        }

        ord.status = "CANCELLED";
        ord.cancelledBy = (cancelledBy == null || cancelledBy.isEmpty()) ? "customer" : cancelledBy;
        history.append(ord, "CANCELLED");

        return new Res(true, "Order #" + ord.orderId + " cancelled and removed from the pending queue.", ord);
    }

    /**
     * A delivery partner sends an order back: it returns to the min-heap so another
     * rider can take it, the rider is free again and a REJECTED event is recorded.
     */
    public Res rejectOrder(int orderId) {
        Order ord = findOrder(orderId);
        if (ord == null) return new Res(false, "Order #" + orderId + " not found.", null);
        if ("DELIVERED".equals(ord.status)) return new Res(false, "Order #" + orderId + " is already delivered and cannot be rejected.", null);
        if ("CANCELLED".equals(ord.status)) return new Res(false, "Order #" + orderId + " is cancelled and cannot be rejected.", null);
        if (!"OUT_FOR_DELIVERY".equals(ord.status)) {
            return new Res(false, "Order #" + orderId + " is not with a delivery partner, so it cannot be rejected.", null);
        }
        if (queue.size() >= OrderHeap.MAX_ORDERS) {
            return new Res(false, "Pending queue is full; order #" + orderId + " stays with its rider.", null);
        }

        int agentIdx = -1;
        for (int i = 0; i < MAX_AGENTS; i++) {
            if (riders[i].agentId == ord.assignedAgentId) {
                agentIdx = i;
                break;
            }
        }
        if (agentIdx < 0) {
            return new Res(false, "Order #" + orderId + " has no delivery partner assigned.", null);
        }

        String riderName = riders[agentIdx].name;
        ord.rejectionCount++;
        ord.lastRejectedBy = riderName;
        ord.lastRejectedAgentId = riders[agentIdx].agentId;

        riders[agentIdx].available = true;
        riders[agentIdx].activeOrderId = -1;

        ord.assignedAgentId = -1;
        ord.assignedAgentName = "Unassigned";
        ord.deliveryDistKm = 0;
        ord.status = "QUEUED";
        ord.accepted = false;

        if (!queue.enqueue(ord)) {
            // capacity was checked above; put the trip back together if it still fails
            ord.status = "OUT_FOR_DELIVERY";
            ord.assignedAgentId = riders[agentIdx].agentId;
            ord.assignedAgentName = riderName;
            riders[agentIdx].available = false;
            riders[agentIdx].activeOrderId = ord.orderId;
            return new Res(false, "Pending queue is full; order #" + orderId + " stays with " + riderName + ".", null);
        }

        history.append(ord, "REJECTED");
        return new Res(true, "Order #" + ord.orderId + " rejected by " + riderName
                + " and returned to the pending queue.", ord);
    }

    /* ==================================================================
     * VIEWS
     * ================================================================== */

    /** Pending orders in priority order (selection sort over a copy of the heap, like the C view). */
    public List<Order> pendingSorted() {
        List<Order> list = new ArrayList<Order>();
        for (int i = 0; i < queue.size(); i++) list.add(queue.at(i));
        for (int i = 0; i < list.size(); i++) {
            for (int j = i + 1; j < list.size(); j++) {
                if (list.get(j).priorityScore < list.get(i).priorityScore) {
                    Order t = list.get(i);
                    list.set(i, list.get(j));
                    list.set(j, t);
                }
            }
        }
        return list;
    }

    /** Orders currently out for delivery, in hash bucket order (like the C view). */
    public List<Order> activeDeliveries() {
        List<Order> out = new ArrayList<Order>();
        for (int i = 0; i < table.capacity(); i++) {
            Order o = table.at(i);
            if (o != null && "OUT_FOR_DELIVERY".equals(o.status)) out.add(o);
        }
        return out;
    }

    public int[] hubDistances() {
        return CityGraph.distancesFrom(0);
    }
}
