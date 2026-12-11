import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.concurrent.Executors;

/**
 * WEB VERSION of the Food Ordering & Delivery Assignment System.
 *
 * Java port of server.c: the same pages, the same JSON API and the same data
 * structures, served with the JDK's built in HTTP server (com.sun.net.httpserver),
 * so no external library is needed.
 *
 * Build:  javac -d out src/*.java
 * Run:    java -cp out FoodOrderingServer          (port 8080, or PORT env var)
 *         java -cp out FoodOrderingServer 9000     (explicit port)
 */
public class FoodOrderingServer {

    private static final FoodSystem sys = new FoodSystem();

    public static void main(String[] args) throws Exception {
        sys.reset();

        int port = 8080;
        String envPort = System.getenv("PORT");
        if (envPort != null && !envPort.trim().isEmpty()) {
            try {
                int p = Integer.parseInt(envPort.trim());
                if (p > 0) port = p;
            } catch (NumberFormatException ignored) {
            }
        }
        if (args.length > 0) {
            try {
                int p = Integer.parseInt(args[0].trim());
                if (p > 0) port = p;
            } catch (NumberFormatException ignored) {
            }
        }

        HttpServer server = HttpServer.create(new InetSocketAddress(port), 32);
        server.createContext("/", new Router());
        // One worker thread, so the shared structures are touched by one request at a time
        // (the C server was serial in exactly the same way).
        server.setExecutor(Executors.newSingleThreadExecutor());
        server.start();

        System.out.println("Belagavi Kitchen Direct Java backend running on http://0.0.0.0:" + port);
        System.out.flush();
    }

    /* ==================================================================
     * HTTP ROUTER
     * ================================================================== */
    static class Router implements HttpHandler {
        @Override
        public void handle(HttpExchange ex) throws IOException {
            try {
                String method = ex.getRequestMethod();
                String raw = ex.getRequestURI().getRawPath();
                String query = ex.getRequestURI().getRawQuery();
                String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);

                if ("OPTIONS".equals(method)) {
                    send(ex, 204, "text/plain", new byte[0]);
                    return;
                }

                if ("GET".equals(method)) {
                    if (raw.equals("/") || raw.equals("/user") || raw.equals("/user.html") || raw.equals("/index.html")) {
                        servePage(ex, "user.html");
                        return;
                    }
                    if (raw.equals("/agents") || raw.equals("/agents.html")) {
                        servePage(ex, "agents.html");
                        return;
                    }
                    if (raw.equals("/admin") || raw.equals("/admin.html")) {
                        servePage(ex, "admin.html");
                        return;
                    }
                    if (raw.equals("/privacy") || raw.equals("/privacy.html")) {
                        servePage(ex, "privacy.html");
                        return;
                    }
                    if (raw.equals("/terms") || raw.equals("/terms.html")) {
                        servePage(ex, "terms.html");
                        return;
                    }
                    if (raw.equals("/health")) {
                        sendJson(ex, 200, "{\"status\":\"ok\"}");
                        return;
                    }
                    if (raw.equals("/favicon.ico")) {
                        String svg = "<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 32 32'>"
                                + "<rect width='32' height='32' rx='6' fill='#15803d'/>"
                                + "<path d='M9 11h14M9 16h14M9 21h9' stroke='#ffffff' stroke-width='2.5' "
                                + "stroke-linecap='round'/></svg>";
                        send(ex, 200, "image/svg+xml", svg.getBytes(StandardCharsets.UTF_8));
                        return;
                    }
                }

                Object req = Json.parse(body);
                StringBuilder out = new StringBuilder();

                /* --- GET /api/menu : BST inorder --- */
                if ("GET".equals(method) && raw.equals("/api/menu")) {
                    out.append("{\"items\":[");
                    boolean first = true;
                    for (MenuItem m : sys.menuItems()) {
                        if (!first) out.append(',');
                        first = false;
                        out.append("{\"id\":").append(m.itemId).append(",\"name\":\"")
                           .append(Json.esc(m.name)).append("\",\"category\":\"")
                           .append(Json.esc(m.category)).append("\",\"price\":")
                           .append(Json.money(m.price)).append('}');
                    }
                    out.append("]}");
                    sendJson(ex, 200, out.toString());
                    return;
                }

                /* --- POST /api/menu : BST insertion --- */
                if ("POST".equals(method) && raw.equals("/api/menu")) {
                    int id = Json.integer(req, "id", -1);
                    double price = Json.dbl(req, "price", -1.0);
                    String name = Json.str(req, "name", "");
                    String cat = Json.str(req, "category", "");
                    if (id <= 0 || price <= 0.0 || name.isEmpty() || cat.isEmpty()) {
                        sendJson(ex, 400, "{\"ok\":false,\"error\":\"Valid positive ID, price, name, and category are required.\"}");
                        return;
                    }
                    if (!sys.menu.insert(id, name, cat, price)) {
                        sendJson(ex, 409, "{\"ok\":false,\"error\":\"Item ID " + id + " already exists in catalog.\"}");
                    } else {
                        sendJson(ex, 200, "{\"ok\":true,\"message\":\"Item #" + id + " added to catalog.\"}");
                    }
                    return;
                }

                /* --- GET /api/cart --- */
                if ("GET".equals(method) && raw.equals("/api/cart")) {
                    out.append("{\"can_undo\":").append(sys.cart.canUndo() ? "true" : "false").append(",\"items\":[");
                    boolean first = true;
                    for (CartItem c = sys.cart.head; c != null; c = c.next) {
                        if (!first) out.append(',');
                        first = false;
                        out.append("{\"id\":").append(c.itemId).append(",\"name\":\"")
                           .append(Json.esc(c.name)).append("\",\"quantity\":").append(c.quantity)
                           .append(",\"unit_price\":").append(Json.money(c.unitPrice)).append('}');
                    }
                    out.append("],\"subtotal\":").append(Json.money(sys.cart.subtotal()))
                       .append(",\"total_count\":").append(sys.cart.totalCount()).append('}');
                    sendJson(ex, 200, out.toString());
                    return;
                }

                /* --- POST /api/cart/add --- */
                if ("POST".equals(method) && raw.equals("/api/cart/add")) {
                    int id = Json.integer(req, "id", -1);
                    int qty = Json.integer(req, "quantity", 1);
                    FoodSystem.Res r = sys.addToCart(id, qty);
                    if (r.ok) {
                        sendJson(ex, 200, "{\"ok\":true,\"message\":\"" + Json.esc(r.message) + "\"}");
                    } else {
                        sendJson(ex, 400, "{\"ok\":false,\"error\":\"" + Json.esc(r.message) + "\"}");
                    }
                    return;
                }

                /* --- POST /api/cart/undo --- */
                if ("POST".equals(method) && raw.equals("/api/cart/undo")) {
                    FoodSystem.Res r = sys.undoCart();
                    if (r.ok) {
                        sendJson(ex, 200, "{\"ok\":true,\"message\":\"" + Json.esc(r.message) + "\"}");
                    } else {
                        sendJson(ex, 400, "{\"ok\":false,\"error\":\"Undo stack is empty.\"}");
                    }
                    return;
                }

                /* --- POST /api/orders --- */
                if ("POST".equals(method) && raw.equals("/api/orders")) {
                    String cname = Json.str(req, "customer_name", "");
                    String addr = Json.str(req, "delivery_address", "");
                    boolean isVip = Json.bool(req, "is_vip", false);

                    FoodSystem.Res r = sys.placeOrder(cname, addr, isVip);
                    if (!r.ok) {
                        sendJson(ex, 400, "{\"ok\":false,\"error\":\"" + Json.esc(r.message) + "\"}");
                    } else {
                        out.append("{\"ok\":true,\"order\":");
                        orderJson(out, r.order, null);
                        out.append('}');
                        sendJson(ex, 200, out.toString());
                    }
                    return;
                }

                /* --- POST /api/orders/cancel --- */
                if ("POST".equals(method) && raw.equals("/api/orders/cancel")) {
                    int oid = Json.integer(req, "order_id", -1);
                    String by = Json.str(req, "cancelled_by", "");
                    if (by.isEmpty()) by = "customer";
                    if (!by.equals("admin")) by = "customer";

                    if (oid <= 0) {
                        sendJson(ex, 400, "{\"ok\":false,\"error\":\"Valid numeric order_id required.\"}");
                        return;
                    }
                    FoodSystem.Res r = sys.cancelOrder(oid, by);
                    if (!r.ok) {
                        sendJson(ex, 400, "{\"ok\":false,\"error\":\"" + Json.esc(r.message) + "\"}");
                    } else {
                        out.append("{\"ok\":true,\"message\":\"").append(Json.esc(r.message))
                           .append("\",\"order\":");
                        orderJson(out, r.order, null);
                        out.append('}');
                        sendJson(ex, 200, out.toString());
                    }
                    return;
                }

                /* --- GET /api/orders/track?id=1001 --- */
                if ("GET".equals(method) && raw.equals("/api/orders/track")) {
                    int oid = -1;
                    if (query != null) {
                        for (String pair : query.split("&")) {
                            int eq = pair.indexOf('=');
                            String k = eq < 0 ? pair : pair.substring(0, eq);
                            String v = eq < 0 ? "" : pair.substring(eq + 1);
                            if (k.equals("id")) {
                                try {
                                    oid = Integer.parseInt(v.trim());
                                } catch (NumberFormatException ignored) {
                                }
                            }
                        }
                    }
                    if (oid <= 0) {
                        sendJson(ex, 400, "{\"ok\":false,\"error\":\"Valid numeric Order ID required.\"}");
                        return;
                    }
                    int[] probes = new int[1];
                    Order ord = sys.findOrder(oid, probes);
                    if (ord == null) {
                        sendJson(ex, 404, "{\"ok\":false,\"error\":\"Order #" + oid + " not found.\"}");
                    } else {
                        out.append("{\"ok\":true,\"probes\":").append(probes[0])
                           .append(",\"bucket\":").append(OrderTable.hash(oid)).append(",\"order\":");
                        orderJson(out, ord, null);
                        out.append('}');
                        sendJson(ex, 200, out.toString());
                    }
                    return;
                }

                /* --- GET /api/agents/state --- */
                if ("GET".equals(method) && raw.equals("/api/agents/state")) {
                    int[] hub = sys.hubDistances();

                    out.append("{\"pending\":[");
                    boolean first = true;
                    for (Order o : sys.pendingSorted()) {
                        if (!first) out.append(',');
                        first = false;
                        orderJson(out, o, null);
                    }
                    out.append("],\"active_deliveries\":[");
                    first = true;
                    for (Order o : sys.activeDeliveries()) {
                        if (!first) out.append(',');
                        first = false;
                        orderJson(out, o, null);
                    }
                    out.append("],\"fleet\":[");
                    for (int i = 0; i < FoodSystem.MAX_AGENTS; i++) {
                        if (i > 0) out.append(',');
                        Rider ag = sys.riders[i];
                        out.append("{\"id\":").append(ag.agentId).append(",\"name\":\"").append(Json.esc(ag.name))
                           .append("\",\"zone\":").append(ag.currentZone)
                           .append(",\"available\":").append(ag.available ? "true" : "false")
                           .append(",\"completed\":").append(ag.completedDeliveries)
                           .append(",\"active_order_id\":").append(ag.activeOrderId)
                           .append(",\"dist_to_hub\":").append(hub[ag.currentZone]).append('}');
                    }
                    out.append("],\"hub_distances\":[");
                    for (int z = 1; z < FoodSystem.MAX_ZONES; z++) {
                        if (z > 1) out.append(',');
                        out.append("{\"zone\":").append(z).append(",\"name\":\"")
                           .append(Json.esc(CityGraph.ZONE_NAMES[z])).append("\",\"km\":")
                           .append(hub[z]).append('}');
                    }
                    out.append("]}");
                    sendJson(ex, 200, out.toString());
                    return;
                }

                /* --- POST /api/agents/dispatch --- */
                if ("POST".equals(method) && raw.equals("/api/agents/dispatch")) {
                    FoodSystem.Res r = sys.dispatchOrder();
                    if (!r.ok) {
                        sendJson(ex, 400, "{\"ok\":false,\"error\":\"" + Json.esc(r.message) + "\"}");
                    } else {
                        out.append("{\"ok\":true,\"message\":\"").append(Json.esc(r.message)).append("\",\"order\":");
                        orderJson(out, r.order, null);
                        out.append('}');
                        sendJson(ex, 200, out.toString());
                    }
                    return;
                }

                /* --- POST /api/agents/deliver --- */
                if ("POST".equals(method) && raw.equals("/api/agents/deliver")) {
                    int oid = Json.integer(req, "order_id", -1);
                    FoodSystem.Res r = sys.deliverOrder(oid);
                    if (!r.ok) {
                        sendJson(ex, 400, "{\"ok\":false,\"error\":\"" + Json.esc(r.message) + "\"}");
                    } else {
                        sendJson(ex, 200, "{\"ok\":true,\"message\":\"" + Json.esc(r.message) + "\"}");
                    }
                    return;
                }

                /* --- POST /api/agents/reject --- */
                if ("POST".equals(method) && raw.equals("/api/agents/reject")) {
                    int oid = Json.integer(req, "order_id", -1);
                    if (oid <= 0) {
                        sendJson(ex, 400, "{\"ok\":false,\"error\":\"Valid numeric order_id required.\"}");
                        return;
                    }
                    FoodSystem.Res r = sys.rejectOrder(oid);
                    if (!r.ok) {
                        sendJson(ex, 400, "{\"ok\":false,\"error\":\"" + Json.esc(r.message) + "\"}");
                    } else {
                        out.append("{\"ok\":true,\"message\":\"").append(Json.esc(r.message)).append("\",\"order\":");
                        orderJson(out, r.order, null);
                        out.append('}');
                        sendJson(ex, 200, out.toString());
                    }
                    return;
                }

                /* --- GET /api/admin/history?reverse=0|1 --- */
                if ("GET".equals(method) && raw.equals("/api/admin/history")) {
                    boolean reverse = query != null && query.contains("reverse=1");
                    out.append("{\"reverse\":").append(reverse ? "true" : "false").append(",\"orders\":[");
                    List<HistoryNode> nodes = reverse ? sys.history.reverse() : sys.history.forward();
                    boolean first = true;
                    for (HistoryNode n : nodes) {
                        if (!first) out.append(',');
                        first = false;
                        orderJson(out, n.orderData, n.event);
                    }
                    out.append("]}");
                    sendJson(ex, 200, out.toString());
                    return;
                }

                /* --- POST /api/reset --- */
                if ("POST".equals(method) && raw.equals("/api/reset")) {
                    sys.reset();
                    sendJson(ex, 200, "{\"ok\":true,\"message\":\"Session reset.\"}");
                    return;
                }

                sendJson(ex, 404, "{\"error\":\"Endpoint not found\"}");
            } finally {
                ex.close();
            }
        }
    }

    /* ==================================================================
     * JSON FOR ONE ORDER (same field names and order as server.c)
     * ================================================================== */
    static void orderJson(StringBuilder b, Order o, String statusOverride) {
        String status = statusOverride != null ? statusOverride : o.status;
        b.append("{\"order_id\":").append(o.orderId)
         .append(",\"customer_name\":\"").append(Json.esc(o.customerName))
         .append("\",\"delivery_address\":\"").append(Json.esc(o.deliveryAddress))
         .append("\",\"dest_zone\":").append(o.destZone)
         .append(",\"zone_name\":\"").append(Json.esc(CityGraph.ZONE_NAMES[o.destZone]))
         .append("\",\"is_vip\":").append(o.isVip ? "true" : "false")
         .append(",\"priority_score\":").append(o.priorityScore)
         .append(",\"total_amount\":").append(Json.money(o.totalAmount))
         .append(",\"status\":\"").append(Json.esc(status))
         .append("\",\"assigned_agent_id\":").append(o.assignedAgentId)
         .append(",\"assigned_agent_name\":\"").append(Json.esc(o.assignedAgentName))
         .append("\",\"cancelled_by\":\"").append(Json.esc(o.cancelledBy))
         .append("\",\"rejection_count\":").append(o.rejectionCount)
         .append(",\"last_rejected_by\":\"").append(Json.esc(o.lastRejectedBy))
         .append("\",\"delivery_dist_km\":").append(o.deliveryDistKm)
         .append(",\"items\":[");
        boolean first = true;
        for (CartItem c = o.itemsHead; c != null; c = c.next) {
            if (!first) b.append(',');
            first = false;
            b.append("{\"id\":").append(c.itemId)
             .append(",\"name\":\"").append(Json.esc(c.name))
             .append("\",\"quantity\":").append(c.quantity)
             .append(",\"unit_price\":").append(Json.money(c.unitPrice)).append('}');
        }
        b.append("]}");
    }

    /* ==================================================================
     * RESPONSE HELPERS
     * ================================================================== */
    static void sendJson(HttpExchange ex, int code, String json) throws IOException {
        send(ex, code, "application/json; charset=utf-8", json.getBytes(StandardCharsets.UTF_8));
    }

    static void send(HttpExchange ex, int code, String contentType, byte[] body) throws IOException {
        ex.getResponseHeaders().set("Content-Type", contentType);
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        ex.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        ex.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
        if (code == 204) {
            ex.sendResponseHeaders(204, -1);
            return;
        }
        ex.sendResponseHeaders(code, body.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(body);
        }
    }

    /** The pages live in public/ next to the project; the working directory is tried too. */
    static void servePage(HttpExchange ex, String name) throws IOException {
        byte[] data = null;
        String[] dirs = { "public", ".", "src/../public" };
        for (String dir : dirs) {
            Path p = Paths.get(dir, name);
            if (Files.isRegularFile(p)) {
                data = Files.readAllBytes(p);
                break;
            }
        }
        if (data == null) {
            byte[] msg = "404 Not Found".getBytes(StandardCharsets.UTF_8);
            send(ex, 404, "text/plain", msg);
            return;
        }
        send(ex, 200, "text/html; charset=utf-8", data);
    }
}
