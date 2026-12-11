import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.List;
import java.util.Locale;

/**
 * CONSOLE VERSION of the Food Ordering & Delivery Assignment System.
 *
 * Same three portals and the same menu flow as the C program (food_ordering_system.c),
 * with the rider accept / reject and the customer / admin cancel actions added on top,
 * all running on the shared data structures in FoodSystem.
 *
 * Build:  javac -d out src/*.java
 * Run:    java -cp out FoodOrderingSystem
 */
public class FoodOrderingSystem {

    private static final FoodSystem sys = new FoodSystem();
    private static BufferedReader in;

    public static void main(String[] args) throws IOException {
        in = new BufferedReader(new InputStreamReader(System.in));
        sys.reset();

        while (true) {
            System.out.println();
            System.out.println("==========================================================================");
            System.out.println("                  FOOD ORDERING & DELIVERY ASSIGNMENT SYSTEM              ");
            System.out.println("==========================================================================");
            System.out.println("  1. User End (Customer Ordering, Cart & Tracking Portal)");
            System.out.println("  2. Agents Appointment End (Fleet Management & Order Dispatch)");
            System.out.println("  3. Admin End (Menu BST Management & DLL Order History)");
            System.out.println("  0. Exit System");
            System.out.println("--------------------------------------------------------------------------");
            System.out.print("  Enter your portal choice: ");

            Integer choice = readInt();
            if (choice == null || choice == 0) {
                System.out.println();
                System.out.println("  Thank you for using the Food Ordering & Assignment System!");
                break;
            }
            switch (choice) {
                case 1: userPortalMenu(); break;
                case 2: agentAppointmentMenu(); break;
                case 3: adminPortalMenu(); break;
                default: System.out.println("  [!] Invalid portal choice. Please select 0-3.");
            }
        }
    }

    /* ==================================================================
     * INPUT HELPERS
     * ================================================================== */
    private static Integer readInt() throws IOException {
        while (true) {
            String line = in.readLine();
            if (line == null) return null;                 // end of input
            line = line.trim();
            if (line.isEmpty()) continue;                  // scanf skips whitespace
            try {
                return Integer.valueOf(line);
            } catch (NumberFormatException e) {
                return null;                               // scanf fails -> leave the menu
            }
        }
    }

    private static String readText() throws IOException {
        String line = in.readLine();
        if (line == null) return "";
        return line.replace("\r", "").trim();
    }

    private static double readPrice() throws IOException {
        String line = readText();
        try {
            return Double.parseDouble(line);
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    private static void rule() {
        System.out.println("--------------------------------------------------------------------------");
    }

    /* ==================================================================
     * USER END: CUSTOMER PORTAL
     * ================================================================== */
    private static void userPortalMenu() throws IOException {
        while (true) {
            System.out.println();
            rule();
            System.out.println("                       USER END: CUSTOMER PORTAL                          ");
            rule();
            System.out.println("  1. View Food Menu Catalog (BST Inorder Traversal - Module 4)");
            System.out.println("  2. Add Item to Customer Cart (Singly Linked List - Module 3)");
            System.out.println("  3. Undo Last Cart Action (LIFO Stack Pop - Module 2)");
            System.out.println("  4. View Current Cart (Singly Linked List Traversal - Module 3)");
            System.out.println("  5. Place Order (Enqueue into Min-Heap Priority Queue - Module 5)");
            System.out.println("  6. Track Order Status by ID (Hash Table with Linear Probing - Module 5)");
            System.out.println("  7. Cancel a Pending Order (Min-Heap Removal + DLL History)");
            System.out.println("  0. Return to Main Menu");
            rule();
            System.out.print("  Enter Customer Portal choice: ");

            Integer choice = readInt();
            if (choice == null || choice == 0) return;

            switch (choice) {
                case 1: displayMenu(); break;
                case 2: {
                    System.out.print("  Enter Menu Item ID to add: ");
                    Integer id = readInt();
                    if (id == null) return;
                    System.out.print("  Enter Quantity: ");
                    Integer qty = readInt();
                    if (qty == null) return;
                    addToCart(id, qty);
                    break;
                }
                case 3: undoLastCartAction(); break;
                case 4: displayCart(); break;
                case 5: {
                    if (sys.cart.isEmpty()) {
                        System.out.println("  [!] Cart is empty! Add items before placing an order.");
                        break;
                    }
                    System.out.print("  Enter Customer Name: ");
                    String name = readText();
                    System.out.print("  Enter Delivery Street Address / Flat / Landmark: ");
                    String addr = readText();
                    int zone = CityGraph.resolveZone(addr);
                    System.out.print("  Order Priority (0 = Regular, 1 = VIP Express [+Rs. 30]): ");
                    Integer vip = readInt();
                    if (vip == null) return;
                    placeCustomerOrder(name, addr, zone, vip != 0);
                    break;
                }
                case 6: {
                    System.out.print("  Enter Order ID to search (e.g., 1001): ");
                    Integer oid = readInt();
                    if (oid == null) return;
                    trackOrderByHash(oid);
                    break;
                }
                case 7: {
                    System.out.print("  Enter Order ID to cancel: ");
                    Integer oid = readInt();
                    if (oid == null) return;
                    cancelOrder(oid, "customer");
                    break;
                }
                default:
                    System.out.println("  [!] Invalid selection. Choose 0-7.");
            }
        }
    }

    private static void displayMenu() {
        System.out.println();
        System.out.println("  +---------+----------------------------+----------------+-------------+");
        System.out.println("  | Item ID | Dish Name                  | Category       | Unit Price  |");
        System.out.println("  +---------+----------------------------+----------------+-------------+");
        for (MenuItem item : sys.menuItems()) {
            System.out.println(String.format(Locale.ROOT, "  | %-7d | %-26s | %-14s | Rs. %7.2f |",
                    item.itemId, item.name, item.category, item.price));
        }
        System.out.println("  +---------+----------------------------+----------------+-------------+");
    }

    private static void addToCart(int itemId, int qty) {
        FoodSystem.Res r = sys.addToCart(itemId, qty);
        if (!r.ok) {
            if (r.message.startsWith("Item ID")) {
                System.out.println("  [!] Menu Item ID " + itemId + " not found in BST Catalog.");
            } else {
                System.out.println("  [!] Quantity must be greater than 0.");
            }
            return;
        }
        MenuItem item = sys.menuItem(itemId);
        CartItem line = sys.cart.find(itemId);
        if (line != null && line.quantity > qty) {
            System.out.println(String.format(Locale.ROOT,
                    "  [+] Updated '%s' quantity by +%d in Cart (New Qty: %d).", item.name, qty, line.quantity));
        } else {
            System.out.println(String.format(Locale.ROOT,
                    "  [+] Added %d x '%s' (Rs. %.2f each) to Cart SLL.", qty, item.name, item.price));
        }
    }

    private static void undoLastCartAction() {
        if (!sys.cart.canUndo()) {
            System.out.println("  [!] Undo Stack is empty. Nothing to undo!");
            return;
        }
        FoodSystem.Res r = sys.undoCart();
        if (!r.ok) {
            System.out.println("  [!] Undo Stack is empty. Nothing to undo!");
            return;
        }
        System.out.println("  [UNDO] " + r.message + " (Stack pop reversed the last add.)");
        System.out.println("         Cart SLL re-walked; a line that reached zero quantity was unlinked.");
    }

    private static void displayCart() {
        if (sys.cart.isEmpty()) {
            System.out.println();
            System.out.println("  [Cart is currently empty]");
            return;
        }
        System.out.println();
        System.out.println("  +---------+----------------------------+-------+------------+------------+");
        System.out.println("  | Item ID | Item Name                  | Qty   | Unit Price | Subtotal   |");
        System.out.println("  +---------+----------------------------+-------+------------+------------+");
        double grandTotal = 0.0;
        for (CartItem c = sys.cart.head; c != null; c = c.next) {
            double sub = c.quantity * c.unitPrice;
            grandTotal += sub;
            System.out.println(String.format(Locale.ROOT, "  | %-7d | %-26s | %-5d | Rs. %6.2f | Rs. %6.2f |",
                    c.itemId, c.name, c.quantity, c.unitPrice, sub));
        }
        System.out.println("  +---------+----------------------------+-------+------------+------------+");
        System.out.println(String.format(Locale.ROOT,
                "  | GRAND TOTAL                                               | Rs. %6.2f |", grandTotal));
        System.out.println("  +-----------------------------------------------------------+------------+");
    }

    private static void placeCustomerOrder(String name, String addr, int zone, boolean vip) {
        FoodSystem.Res r = sys.placeOrder(name, addr, vip);
        if (!r.ok) {
            System.out.println("  [!] Cannot place order: " + r.message);
            return;
        }
        Order o = r.order;
        System.out.println();
        System.out.println(String.format(Locale.ROOT, "  [ORDER CONFIRMED] Order ID: #%d | Customer: %s | Mode: %s",
                o.orderId, o.customerName, o.isVip ? "EXPRESS (VIP Priority)" : "REGULAR"));
        System.out.println("                    Delivery Address: " + o.deliveryAddress);
        System.out.println(String.format(Locale.ROOT, "                    Destination Zone: %s | Total Bill: Rs. %.2f",
                CityGraph.ZONE_NAMES[zone], o.totalAmount));
    }

    private static void trackOrderByHash(int orderId) {
        int[] probes = new int[1];
        Order ord = sys.findOrder(orderId, probes);
        if (ord == null) {
            System.out.println();
            System.out.println(String.format(Locale.ROOT, "  [!] Order ID #%d not found in Hash Table (Probes: %d).",
                    orderId, probes[0]));
            return;
        }
        System.out.println();
        System.out.println(String.format(Locale.ROOT, "  === HASH TABLE O(1) ORDER LOOKUP (Found in %d probe%s) ===",
                probes[0], probes[0] == 1 ? "" : "s"));
        System.out.println(String.format(Locale.ROOT, "  Order ID         : #%d (Hash Bucket Index: %d)",
                ord.orderId, OrderTable.hash(ord.orderId)));
        System.out.println("  Customer Name    : " + ord.customerName);
        System.out.println("  Delivery Address : " + ord.deliveryAddress);
        System.out.println("  Priority Tier    : " + (ord.isVip ? "EXPRESS (VIP)" : "REGULAR"));
        System.out.println("  Destination Zone : " + CityGraph.ZONE_NAMES[ord.destZone]);
        System.out.println("  Current Status   : " + ord.status);
        System.out.println("  Assigned Partner : " + ord.assignedAgentName);
        System.out.println(String.format(Locale.ROOT, "  Total Bill       : Rs. %.2f", ord.totalAmount));
        System.out.println("  Ordered Items (Singly Linked List):");
        for (CartItem c = ord.itemsHead; c != null; c = c.next) {
            System.out.println(String.format(Locale.ROOT, "    - %d x %s (Rs. %.2f each)",
                    c.quantity, c.name, c.unitPrice));
        }
    }

    private static void cancelOrder(int orderId, String by) {
        FoodSystem.Res r = sys.cancelOrder(orderId, by);
        if (!r.ok) {
            System.out.println("  [!] " + r.message);
            return;
        }
        System.out.println();
        System.out.println("  [ORDER CANCELLED] " + r.message);
        System.out.println("  Removed from the Min-Heap with a real reheapify (last leaf moved in, then sifted down/up).");
        System.out.println("  Hash entry marked CANCELLED and a CANCELLED event appended to the history DLL.");
    }

    /* ==================================================================
     * AGENTS END: FLEET & DISPATCH
     * ================================================================== */
    private static void agentAppointmentMenu() throws IOException {
        while (true) {
            System.out.println();
            rule();
            System.out.println("             AGENTS APPOINTMENT END: FLEET & DISPATCH CENTER              ");
            rule();
            System.out.println("  1. View Pending Orders Queue (Min-Heap Inspection - Module 5)");
            System.out.println("  2. Stage 1: Dispatch Next Order to Nearest Rider (Status: OUT_FOR_DELIVERY)");
            System.out.println("  3. View In-Transit Deliveries (Active Assigned Trips)");
            System.out.println("  4. Stage 2: Mark Order as Delivered by Rider (Status: DELIVERED)");
            System.out.println("  5. View Delivery Fleet Status & Availability (Graph - Module 5)");
            System.out.println("  6. Rider Accepts an Assigned Trip (Confirm Pickup)");
            System.out.println("  7. Rider Rejects a Trip (Return Order to Priority Queue)");
            System.out.println("  0. Return to Main Menu");
            rule();
            System.out.print("  Enter Agent Appointment choice: ");

            Integer choice = readInt();
            if (choice == null || choice == 0) return;

            switch (choice) {
                case 1: displayPendingOrdersPQ(); break;
                case 2: dispatchOrderToRider(); break;
                case 3: displayActiveDeliveries(); break;
                case 4: {
                    displayActiveDeliveries();
                    System.out.print("  Enter Order ID to mark as DELIVERED: ");
                    Integer oid = readInt();
                    if (oid == null) return;
                    markOrderDeliveredByRider(oid);
                    break;
                }
                case 5: displayDeliveryAgents(); break;
                case 6: {
                    displayActiveDeliveries();
                    System.out.print("  Enter Order ID the rider accepts: ");
                    Integer oid = readInt();
                    if (oid == null) return;
                    FoodSystem.Res r = sys.acceptOrder(oid);
                    System.out.println((r.ok ? "  [ACCEPTED] " : "  [!] ") + r.message);
                    break;
                }
                case 7: {
                    displayActiveDeliveries();
                    System.out.print("  Enter Order ID the rider rejects: ");
                    Integer oid = readInt();
                    if (oid == null) return;
                    FoodSystem.Res r = sys.rejectOrder(oid);
                    System.out.println((r.ok ? "  [REJECTED] " : "  [!] ") + r.message);
                    break;
                }
                default:
                    System.out.println("  [!] Invalid selection. Choose 0-7.");
            }
        }
    }

    private static void displayPendingOrdersPQ() {
        if (sys.queue.isEmpty()) {
            System.out.println();
            System.out.println("  [No pending orders in the Priority Queue]");
            return;
        }
        System.out.println();
        System.out.println("  +----------+----------------------+---------+------------+--------------+");
        System.out.println("  | Order ID | Customer Name        | Type    | Dest Zone  | Total Amount |");
        System.out.println("  +----------+----------------------+---------+------------+--------------+");
        for (Order o : sys.pendingSorted()) {
            System.out.println(String.format(Locale.ROOT, "  | %-8d | %-20s | %-7s | Zone %-5d | Rs. %8.2f |",
                    o.orderId, o.customerName, o.isVip ? "EXPRESS" : "REGULAR", o.destZone, o.totalAmount));
        }
        System.out.println("  +----------+----------------------+---------+------------+--------------+");
    }

    private static void dispatchOrderToRider() {
        if (sys.queue.isEmpty()) {
            System.out.println();
            System.out.println("  [!] No pending orders in the Priority Queue to dispatch.");
            return;
        }
        int[] hub = sys.hubDistances();
        FoodSystem.Res r = sys.dispatchOrder();
        if (!r.ok) {
            System.out.println();
            System.out.println("  [!] All delivery partners are currently busy out on delivery! "
                    + "Wait for an agent to complete delivery.");
            return;
        }
        Order ord = r.order;
        Rider ag = null;
        for (int i = 0; i < FoodSystem.MAX_AGENTS; i++) {
            if (sys.riders[i].agentId == ord.assignedAgentId) ag = sys.riders[i];
        }
        System.out.println();
        System.out.println("  ======================================================================");
        System.out.println("  [STAGE 1: ORDER DISPATCHED TO RIDER]");
        System.out.println(String.format(Locale.ROOT, "  Order ID         : #%d (%s) for %s",
                ord.orderId, ord.isVip ? "EXPRESS VIP" : "REGULAR", ord.customerName));
        System.out.println("  Delivery Address : " + ord.deliveryAddress);
        System.out.println(String.format(Locale.ROOT,
                "  Assigned Partner : %s (Agent ID: %d) [STATUS: BUSY / IN-TRANSIT]", ag.name, ag.agentId));
        System.out.println(String.format(Locale.ROOT,
                "  Route Planned    : Partner at Zone %d -> Hub (Zone 0) [%d km] -> %s [%d km]",
                ag.currentZone, hub[ag.currentZone], CityGraph.ZONE_NAMES[ord.destZone], hub[ord.destZone]));
        System.out.println(String.format(Locale.ROOT,
                "  Total Route Dist : %d km (via Dijkstra's Shortest Path)", ord.deliveryDistKm));
        System.out.println("  Order Status     : OUT_FOR_DELIVERY (Waiting for Rider delivery confirmation)");
        System.out.println("  ======================================================================");
    }

    private static void displayActiveDeliveries() {
        List<Order> active = sys.activeDeliveries();
        System.out.println();
        System.out.println("  === ACTIVE RIDER DELIVERIES IN TRANSIT (OUT FOR DELIVERY) ===");
        System.out.println("  +----------+----------------------+--------------------+--------------------------------------+----------+");
        System.out.println("  | Order ID | Customer Name        | Assigned Partner   | Delivery Address                     | Distance |");
        System.out.println("  +----------+----------------------+--------------------+--------------------------------------+----------+");
        if (active.isEmpty()) {
            System.out.println("  |                     No active in-transit deliveries at this time                                   |");
        } else {
            for (Order o : active) {
                System.out.println(String.format(Locale.ROOT, "  | %-8d | %-20s | %-18s | %-36.36s | %5d km |",
                        o.orderId, o.customerName, o.assignedAgentName, o.deliveryAddress, o.deliveryDistKm));
            }
        }
        System.out.println("  +----------+----------------------+--------------------+--------------------------------------+----------+");
        for (Order o : active) {
            System.out.println(String.format(Locale.ROOT, "  Trip #%d: %s %s",
                    o.orderId,
                    o.accepted ? "ACCEPTED by" : "OFFERED to",
                    o.assignedAgentName + (o.accepted ? " (pickup confirmed)" : " (waiting for rider accept)")));
        }
    }

    private static void markOrderDeliveredByRider(int orderId) {
        FoodSystem.Res r = sys.deliverOrder(orderId);
        if (!r.ok) {
            System.out.println("  [!] " + r.message);
            return;
        }
        Order ord = r.order;
        Rider ag = null;
        for (int i = 0; i < FoodSystem.MAX_AGENTS; i++) {
            if (sys.riders[i].agentId == ord.assignedAgentId) ag = sys.riders[i];
        }
        System.out.println();
        System.out.println("  ======================================================================");
        System.out.println("  [STAGE 2: DELIVERY CONFIRMED BY RIDER]");
        System.out.println(String.format(Locale.ROOT, "  Order ID         : #%d successfully marked as DELIVERED!", ord.orderId));
        System.out.println(String.format(Locale.ROOT, "  Customer         : %s | Destination: %s",
                ord.customerName, CityGraph.ZONE_NAMES[ord.destZone]));
        if (ag != null) {
            System.out.println(String.format(Locale.ROOT,
                    "  Rider Status     : %s (Agent ID: %d) is now AVAILABLE at Zone %d",
                    ag.name, ag.agentId, ag.currentZone));
            System.out.println(String.format(Locale.ROOT,
                    "  Rider Completed  : %d total successful deliveries", ag.completedDeliveries));
        }
        System.out.println("  History Recorded : Appended to Doubly Linked List Order History (Module 3)");
        System.out.println("  ======================================================================");
    }

    private static void displayDeliveryAgents() {
        int[] hub = sys.hubDistances();
        System.out.println();
        System.out.println("  +----------+------------------+----------------------------+-------------+---------------+-----------+");
        System.out.println("  | Agent ID | Partner Name     | Current Zone               | Dist to Hub | Status        | Completed |");
        System.out.println("  +----------+------------------+----------------------------+-------------+---------------+-----------+");
        for (int i = 0; i < FoodSystem.MAX_AGENTS; i++) {
            Rider ag = sys.riders[i];
            String status = ag.available ? "AVAILABLE" : "BUSY (#" + ag.activeOrderId + ")";
            System.out.println(String.format(Locale.ROOT, "  | %-8d | %-16s | Zone %-2d (%-16.16s) | %8d km | %-13s | %-9d |",
                    ag.agentId, ag.name, ag.currentZone,
                    CityGraph.ZONE_NAMES[ag.currentZone].substring(8),
                    hub[ag.currentZone], status, ag.completedDeliveries));
        }
        System.out.println("  +----------+------------------+----------------------------+-------------+---------------+-----------+");
    }

    /* ==================================================================
     * ADMIN END
     * ================================================================== */
    private static void adminPortalMenu() throws IOException {
        while (true) {
            System.out.println();
            rule();
            System.out.println("                     ADMIN END: SYSTEM & CATALOG PORTAL                   ");
            rule();
            System.out.println("  1. Add New Dish to Menu Catalog (BST Insertion - Module 4)");
            System.out.println("  2. View Delivered Order History (Doubly Linked List - Module 3)");
            System.out.println("  3. Cancel a Pending Order as Admin (Min-Heap Removal)");
            System.out.println("  0. Return to Main Menu");
            rule();
            System.out.print("  Enter Admin Portal choice: ");

            Integer choice = readInt();
            if (choice == null || choice == 0) return;

            switch (choice) {
                case 1: {
                    System.out.print("  Enter new Item ID: ");
                    Integer id = readInt();
                    if (id == null) return;
                    System.out.print("  Enter Dish Name: ");
                    String name = readText();
                    System.out.print("  Enter Category: ");
                    String cat = readText();
                    System.out.print("  Enter Price (Rs.): ");
                    double price = readPrice();
                    if (!sys.menu.insert(id, name, cat, price)) {
                        System.out.println("  [!] Item ID " + id + " already exists in the Menu BST.");
                    } else {
                        System.out.println(String.format(Locale.ROOT, "  [+] Added '%s' (ID: %d) to Menu BST.", name, id));
                    }
                    break;
                }
                case 2: {
                    System.out.print("  Traversal Order (0 = Forward [Oldest First], 1 = Reverse [Newest First]): ");
                    Integer rev = readInt();
                    if (rev == null) return;
                    displayOrderHistoryDLL(rev != 0);
                    break;
                }
                case 3: {
                    System.out.print("  Enter Order ID to cancel: ");
                    Integer oid = readInt();
                    if (oid == null) return;
                    cancelOrder(oid, "admin");
                    break;
                }
                default:
                    System.out.println("  [!] Invalid selection. Choose 0-3.");
            }
        }
    }

    private static void displayOrderHistoryDLL(boolean reverse) {
        if (sys.history.isEmpty()) {
            System.out.println();
            System.out.println("  [Order History Doubly Linked List is empty]");
            return;
        }
        System.out.println();
        System.out.println(String.format("  === COMPLETED ORDER HISTORY (%s TRAVERSAL OF DLL) ===",
                reverse ? "REVERSE (Newest to Oldest)" : "FORWARD (Oldest to Newest)"));
        System.out.println("  +----------+------------------+---------+------------------+----------+------------+");
        System.out.println("  | Order ID | Customer         | Type    | Delivery Partner | Distance | Bill Total |");
        System.out.println("  +----------+------------------+---------+------------------+----------+------------+");
        List<HistoryNode> nodes = reverse ? sys.history.reverse() : sys.history.forward();
        for (HistoryNode n : nodes) {
            Order o = n.orderData;
            String partner = "REJECTED".equals(n.event) ? o.lastRejectedBy : o.assignedAgentName;
            System.out.println(String.format(Locale.ROOT, "  | %-8d | %-16s | %-7s | %-16s | %5d km | Rs. %6.2f |",
                    o.orderId, o.customerName, o.isVip ? "EXPRESS" : "REGULAR", partner,
                    o.deliveryDistKm, o.totalAmount));
        }
        System.out.println("  +----------+------------------+---------+------------------+----------+------------+");
        System.out.println("  (Each row is one history node; a rider rejection is logged as REJECTED and a cancel as CANCELLED.)");
    }
}
