import java.util.Comparator;

public final class InventoryComparators {
    private InventoryComparators() {
    }

    public static final Comparator<InventoryItem> BY_ID =
            Comparator.comparingInt(InventoryItem::getId);

    public static final Comparator<InventoryItem> BY_NAME =
            Comparator.comparing(InventoryItem::getName, String.CASE_INSENSITIVE_ORDER)
                    .thenComparingInt(InventoryItem::getId);

    public static final Comparator<InventoryItem> BY_CATEGORY =
            Comparator.comparing(InventoryItem::getCategory, String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(BY_NAME);

    public static final Comparator<InventoryItem> BY_PRICE_ASC =
            Comparator.comparingDouble(InventoryItem::getPrice)
                    .thenComparingInt(InventoryItem::getId);

    public static final Comparator<InventoryItem> BY_PRICE_DESC =
            BY_PRICE_ASC.reversed();

    public static final Comparator<InventoryItem> BY_RATING_DESC =
            Comparator.comparingDouble(InventoryItem::getRating)
                    .reversed()
                    .thenComparing(BY_NAME);

    public static final Comparator<InventoryItem> BY_QUANTITY_ASC =
            Comparator.comparingInt(InventoryItem::getQuantity)
                    .thenComparing(BY_NAME);

    public static final Comparator<InventoryItem> BY_QUANTITY_DESC =
            BY_QUANTITY_ASC.reversed();
}
