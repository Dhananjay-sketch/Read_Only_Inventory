import java.util.Objects;

public final class InventoryItem {
    private final int id;
    private final String name;
    private final String category;
    private final double price;
    private final int quantity;
    private final double rating;

    public InventoryItem(int id, String name, String category, double price, int quantity, double rating) {
        if (id <= 0) {
            throw new IllegalArgumentException("id must be positive");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        if (category == null || category.isBlank()) {
            throw new IllegalArgumentException("category must not be blank");
        }
        if (price < 0) {
            throw new IllegalArgumentException("price must not be negative");
        }
        if (quantity < 0) {
            throw new IllegalArgumentException("quantity must not be negative");
        }
        if (rating < 0 || rating > 5) {
            throw new IllegalArgumentException("rating must be between 0 and 5");
        }

        this.id = id;
        this.name = name;
        this.category = category;
        this.price = price;
        this.quantity = quantity;
        this.rating = rating;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }

    public double getPrice() {
        return price;
    }

    public int getQuantity() {
        return quantity;
    }

    public double getRating() {
        return rating;
    }

    public double inventoryValue() {
        return price * quantity;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof InventoryItem other)) {
            return false;
        }
        return id == other.id
                && Double.compare(price, other.price) == 0
                && quantity == other.quantity
                && Double.compare(rating, other.rating) == 0
                && Objects.equals(name, other.name)
                && Objects.equals(category, other.category);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name, category, price, quantity, rating);
    }

    @Override
    public String toString() {
        return "InventoryItem{"
                + "id=" + id
                + ", name='" + name + '\''
                + ", category='" + category + '\''
                + ", price=" + price
                + ", quantity=" + quantity
                + ", rating=" + rating
                + '}';
    }
}
