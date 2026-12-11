/** MODULE 5: static hash table with linear probing for O(1) order lookup by Order ID. */
public class OrderTable {

    private final Order[] table = new Order[FoodSystem.HASH_SIZE];

    public void clear() {
        for (int i = 0; i < table.length; i++) table[i] = null;
    }

    public static int hash(int orderId) {
        return orderId % FoodSystem.HASH_SIZE;
    }

    public boolean insert(Order ord) {
        int idx = hash(ord.orderId);
        int start = idx;
        while (table[idx] != null) {
            idx = (idx + 1) % FoodSystem.HASH_SIZE;
            if (idx == start) return false;      // table full
        }
        table[idx] = ord;
        return true;
    }

    /**
     * Look the order up. probesOut[0] receives the number of probes used,
     * which is what the console prints to show the hashing at work.
     */
    public Order search(int orderId, int[] probesOut) {
        int idx = hash(orderId);
        int start = idx;
        int probes = 1;
        while (table[idx] != null) {
            if (table[idx].orderId == orderId) {
                if (probesOut != null) probesOut[0] = probes;
                return table[idx];
            }
            idx = (idx + 1) % FoodSystem.HASH_SIZE;
            probes++;
            if (idx == start) break;
        }
        if (probesOut != null) probesOut[0] = probes;
        return null;
    }

    public Order at(int i) {
        return table[i];
    }

    public int capacity() {
        return table.length;
    }
}
