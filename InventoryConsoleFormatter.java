import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class InventoryConsoleFormatter {
    private InventoryConsoleFormatter() {
    }

    public static void printHeader(String title) {
        String border = "=".repeat(Math.max(title.length(), 20));
        System.out.println();
        System.out.println(border);
        System.out.println(title);
        System.out.println(border);
    }

    public static void printItems(List<InventoryItem> items) {
        if (items.isEmpty()) {
            System.out.println("No inventory items found.");
            return;
        }

        String rowFormat = "%-5s %-30s %-15s %12s %10s %8s %14s%n";
        System.out.printf(rowFormat, "ID", "Name", "Category", "Price", "Quantity", "Rating", "Value");
        System.out.println("-".repeat(102));
        for (InventoryItem item : items) {
            System.out.printf(
                    rowFormat,
                    item.getId(),
                    truncate(item.getName(), 30),
                    truncate(item.getCategory(), 15),
                    formatCurrency(item.getPrice()),
                    item.getQuantity(),
                    String.format("%.1f", item.getRating()),
                    formatCurrency(item.inventoryValue())
            );
        }
        System.out.println("-".repeat(102));
        System.out.println("Total rows: " + items.size());
    }

    public static void printPriceSearchResult(Optional<InventoryItem> item) {
        if (item.isPresent()) {
            printItems(List.of(item.get()));
        } else {
            System.out.println("No item found with the exact price provided.");
        }
    }

    public static void printAveragePricePerCategory(Map<String, Double> averagePricePerCategory) {
        if (averagePricePerCategory.isEmpty()) {
            System.out.println("No category analytics available.");
            return;
        }
        System.out.printf("%-20s %-20s%n", "Category", "Average Price");
        System.out.println("-".repeat(40));
        averagePricePerCategory.forEach((category, averagePrice) ->
                System.out.printf("%-20s %-20s%n", category, formatCurrency(averagePrice)));
    }

    public static void printCountPerCategory(Map<String, Long> countPerCategory) {
        if (countPerCategory.isEmpty()) {
            System.out.println("No category counts available.");
            return;
        }
        System.out.printf("%-20s %-10s%n", "Category", "Item Count");
        System.out.println("-".repeat(30));
        countPerCategory.forEach((category, count) ->
                System.out.printf("%-20s %-10d%n", category, count));
    }

    public static void printCategoryAnalytics(List<CategoryAnalytics> analytics) {
        if (analytics.isEmpty()) {
            System.out.println("No category analytics available.");
            return;
        }
        System.out.printf("%-20s %-20s %-12s%n", "Category", "Average Price", "Item Count");
        System.out.println("-".repeat(54));
        for (CategoryAnalytics entry : analytics) {
            System.out.printf(
                    "%-20s %-20s %-12d%n",
                    entry.category(),
                    formatCurrency(entry.averagePrice()),
                    entry.itemCount()
            );
        }
    }

    public static void printBenchmarkResults(List<BenchmarkResult> results) {
        if (results.isEmpty()) {
            System.out.println("No benchmark results available.");
            return;
        }
        System.out.printf("%-26s %-12s %-16s %-16s %-16s%n",
                "Operation", "Iterations", "Average (ms)", "Min (ms)", "Max (ms)");
        System.out.println("-".repeat(88));
        for (BenchmarkResult result : results) {
            System.out.printf("%-26s %-12d %-16.6f %-16.6f %-16.6f%n",
                    result.operation(),
                    result.iterations(),
                    nanosToMillis(result.averageNanos()),
                    nanosToMillis(result.minNanos()),
                    nanosToMillis(result.maxNanos()));
        }
    }

    public static String formatCurrency(double value) {
        return String.format("$%,.2f", value);
    }

    private static double nanosToMillis(long nanos) {
        return nanos / 1_000_000.0d;
    }

    private static String truncate(String text, int maxLength) {
        if (text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, maxLength - 3) + "...";
    }
}
