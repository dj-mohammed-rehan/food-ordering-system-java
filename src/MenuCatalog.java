import java.util.ArrayList;
import java.util.List;

/** MODULE 4: Binary Search Tree for the menu catalog (insert, search, inorder). */
public class MenuCatalog {

    private MenuItem root;

    public void clear() {
        root = null;
    }

    public boolean insert(int id, String name, String category, double price) {
        boolean[] added = new boolean[] { false };
        root = insert(root, id, name, category, price, added);
        return added[0];
    }

    private MenuItem insert(MenuItem node, int id, String name, String category, double price, boolean[] added) {
        if (node == null) {
            added[0] = true;
            return new MenuItem(id, name, category, price);
        }
        if (id < node.itemId) {
            node.left = insert(node.left, id, name, category, price, added);
        } else if (id > node.itemId) {
            node.right = insert(node.right, id, name, category, price, added);
        }
        return node;
    }

    public MenuItem search(int id) {
        MenuItem node = root;
        while (node != null) {
            if (id == node.itemId) return node;
            node = id < node.itemId ? node.left : node.right;
        }
        return null;
    }

    /** Inorder traversal: the catalog comes out sorted by Item ID. */
    public List<MenuItem> inorder() {
        List<MenuItem> out = new ArrayList<MenuItem>();
        inorder(root, out);
        return out;
    }

    private void inorder(MenuItem node, List<MenuItem> out) {
        if (node == null) return;
        inorder(node.left, out);
        out.add(node);
        inorder(node.right, out);
    }

    public MenuItem root() {
        return root;
    }
}
