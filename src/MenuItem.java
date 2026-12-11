/** MODULE 1 & 4: one node of the Binary Search Tree that holds the menu catalog. */
public class MenuItem {
    public int itemId;
    public String name;
    public String category;
    public double price;
    public MenuItem left;
    public MenuItem right;

    public MenuItem(int itemId, String name, String category, double price) {
        this.itemId = itemId;
        this.name = name;
        this.category = category;
        this.price = price;
    }
}
