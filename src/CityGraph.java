/**
 * MODULE 5: weighted undirected graph of city zones.
 * Edge weight 0 in the matrix means "no direct road"; Dijkstra gives the shortest km.
 */
public class CityGraph {

    public static final int N = 6;

    public static final String[] ZONE_NAMES = {
        "Zone 0: Central Kitchen Hub (RPD Cross)",
        "Zone 1: Tilakwadi",
        "Zone 2: Shahapur",
        "Zone 3: Vadgaon",
        "Zone 4: Sadashiv Nagar",
        "Zone 5: Udyambag Industrial Area"
    };

    /** Distances in km between neighbouring zones. */
    private static final int[][] W = {
        /* Z0  Z1  Z2  Z3  Z4  Z5 */
        {  0,  2,  4,  0,  6,  5 },  /* Z0: Central Kitchen Hub */
        {  2,  0,  3,  4,  0,  3 },  /* Z1: Tilakwadi */
        {  4,  3,  0,  2,  5,  0 },  /* Z2: Shahapur */
        {  0,  4,  2,  0,  0,  4 },  /* Z3: Vadgaon */
        {  6,  0,  5,  0,  0,  7 },  /* Z4: Sadashiv Nagar */
        {  5,  3,  0,  4,  7,  0 }   /* Z5: Udyambag */
    };

    /** Dijkstra from srcZone: shortest distance to every zone (INF = 9999 when unreachable). */
    public static int[] distancesFrom(int srcZone) {
        boolean[] visited = new boolean[N];
        int[] dist = new int[N];
        for (int i = 0; i < N; i++) dist[i] = FoodSystem.INF;
        dist[srcZone] = 0;

        for (int count = 0; count < N - 1; count++) {
            int min = FoodSystem.INF;
            int u = -1;
            for (int v = 0; v < N; v++) {
                if (!visited[v] && dist[v] <= min) {
                    min = dist[v];
                    u = v;
                }
            }
            if (u == -1) break;
            visited[u] = true;
            for (int v = 0; v < N; v++) {
                if (!visited[v] && W[u][v] != 0 && dist[u] != FoodSystem.INF
                        && dist[u] + W[u][v] < dist[v]) {
                    dist[v] = dist[u] + W[u][v];
                }
            }
        }
        return dist;
    }

    public static int weight(int a, int b) {
        return W[a][b];
    }

    /**
     * Work out the delivery zone from a free-text address.
     * Known localities map straight to their zone; any other address falls back to a
     * hash of the text so it still lands in zone 1..5.
     */
    public static int resolveZone(String address) {
        String lower = address == null ? "" : address.toLowerCase();

        if (lower.contains("tilakwadi") || lower.contains("congress") || lower.contains("rpd")) return 1;
        if (lower.contains("shahapur") || lower.contains("nath pai") || lower.contains("khade")) return 2;
        if (lower.contains("vadgaon") || lower.contains("angol") || lower.contains("madhavpur")) return 3;
        if (lower.contains("sadashiv") || lower.contains("shrinagar") || lower.contains("hindwadi")) return 4;
        if (lower.contains("udyambag") || lower.contains("industrial") || lower.contains("machhe")) return 5;

        long hash = 0;
        for (int i = 0; i < lower.length(); i++) {
            hash = (hash * 31 + lower.charAt(i)) % (N - 1);
        }
        return (int) (hash + 1);   /* 1 to 5 */
    }
}
