import java.util.List;

public final class InventoryDataLoader {
    private InventoryDataLoader() {
    }

    public static List<InventoryItem> loadSampleData() {
        return List.of(
                new InventoryItem(101, "ThinkPad X1 Carbon", "Electronics", 1499.99, 12, 4.8),
                new InventoryItem(102, "MacBook Air M3", "Electronics", 1349.00, 9, 4.7),
                new InventoryItem(103, "Dell UltraSharp 27", "Electronics", 429.50, 20, 4.6),
                new InventoryItem(104, "Mechanical Keyboard", "Electronics", 119.99, 34, 4.5),
                new InventoryItem(105, "Noise Cancelling Headphones", "Electronics", 299.99, 14, 4.7),
                new InventoryItem(201, "Ergonomic Office Chair", "Furniture", 389.00, 6, 4.4),
                new InventoryItem(202, "Standing Desk", "Furniture", 699.00, 5, 4.6),
                new InventoryItem(203, "Bookshelf", "Furniture", 159.99, 11, 4.2),
                new InventoryItem(204, "Conference Table", "Furniture", 899.00, 2, 4.5),
                new InventoryItem(301, "Ballpoint Pen Pack", "Stationery", 12.50, 120, 4.1),
                new InventoryItem(302, "A4 Notebook Set", "Stationery", 24.75, 80, 4.3),
                new InventoryItem(303, "Permanent Marker Set", "Stationery", 18.25, 45, 4.0),
                new InventoryItem(304, "Desk Organizer", "Stationery", 29.99, 26, 4.4),
                new InventoryItem(401, "Industrial Drill", "Hardware", 249.99, 8, 4.6),
                new InventoryItem(402, "Toolbox Kit", "Hardware", 179.49, 13, 4.5),
                new InventoryItem(403, "Safety Gloves", "Hardware", 15.99, 64, 4.2),
                new InventoryItem(404, "LED Work Light", "Hardware", 54.95, 17, 4.3),
                new InventoryItem(501, "Water Bottle Crate", "Utilities", 39.99, 30, 4.1),
                new InventoryItem(502, "Air Purifier", "Utilities", 219.00, 7, 4.4),
                new InventoryItem(503, "First Aid Kit", "Utilities", 44.90, 18, 4.8)
        );
    }
}
