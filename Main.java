import java.util.List;
import java.util.Optional;
import java.util.Scanner;
import java.util.concurrent.CompletableFuture;

public class Main {
    private final InventoryService inventoryService;
    private final Scanner scanner;

    public Main(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
        this.scanner = new Scanner(System.in);
    }

    public static void main(String[] args) {
        try (InventoryService inventoryService = new InventoryService(InventoryDataLoader.loadSampleData())) {
            Main application = new Main(inventoryService);
            application.run();
        }
    }

    private void run() {
        boolean running = true;
        while (running) {
            InventoryConsoleFormatter.printHeader("Read-Only Inventory Management System");
            System.out.println("1. View all items");
            System.out.println("2. Search");
            System.out.println("3. Filter");
            System.out.println("4. Sort");
            System.out.println("5. Analytics");
            System.out.println("6. Benchmark performance");
            System.out.println("7. Concurrent read demo");
            System.out.println("0. Exit");
            int choice = readInt("Select an option: ");

            switch (choice) {
                case 1 -> showAllItems();
                case 2 -> showSearchMenu();
                case 3 -> showFilterMenu();
                case 4 -> showSortMenu();
                case 5 -> showAnalyticsMenu();
                case 6 -> runBenchmark();
                case 7 -> showConcurrentReadDemo();
                case 0 -> running = false;
                default -> System.out.println("Invalid option. Please try again.");
            }
        }

        System.out.println("Application closed.");
    }

    private void showAllItems() {
        InventoryConsoleFormatter.printHeader("All Inventory Items");
        InventoryConsoleFormatter.printItems(inventoryService.getAllItems());
        waitForEnter();
    }

    private void showSearchMenu() {
        InventoryConsoleFormatter.printHeader("Search Menu");
        System.out.println("1. Search by name");
        System.out.println("2. Search by category");
        System.out.println("3. Search by price range");
        System.out.println("4. Binary search by exact price");
        System.out.println("5. Find by item id");
        System.out.println("0. Back");

        int choice = readInt("Select a search option: ");
        switch (choice) {
            case 1 -> {
                String name = readLine("Enter name or partial name: ");
                InventoryConsoleFormatter.printHeader("Search Results");
                InventoryConsoleFormatter.printItems(inventoryService.searchByName(name));
                waitForEnter();
            }
            case 2 -> {
                String category = readLine("Enter category: ");
                InventoryConsoleFormatter.printHeader("Category Results");
                InventoryConsoleFormatter.printItems(inventoryService.filterByCategory(category));
                waitForEnter();
            }
            case 3 -> {
                double min = readDouble("Enter minimum price: ");
                double max = readDouble("Enter maximum price: ");
                InventoryConsoleFormatter.printHeader("Price Range Results");
                try {
                    InventoryConsoleFormatter.printItems(inventoryService.getItemsInPriceRange(min, max));
                } catch (IllegalArgumentException exception) {
                    System.out.println(exception.getMessage());
                }
                waitForEnter();
            }
            case 4 -> {
                double price = readDouble("Enter exact price: ");
                InventoryConsoleFormatter.printHeader("Binary Search Result");
                Optional<InventoryItem> result = inventoryService.binarySearchByExactPrice(price);
                InventoryConsoleFormatter.printPriceSearchResult(result);
                waitForEnter();
            }
            case 5 -> {
                int id = readInt("Enter item id: ");
                InventoryConsoleFormatter.printHeader("Lookup by Id");
                Optional<InventoryItem> result = inventoryService.findById(id);
                if (result.isPresent()) {
                    InventoryConsoleFormatter.printItems(List.of(result.get()));
                } else {
                    System.out.println("No item found for id " + id);
                }
                waitForEnter();
            }
            case 0 -> {
            }
            default -> {
                System.out.println("Invalid option. Please try again.");
                waitForEnter();
            }
        }
    }

    private void showFilterMenu() {
        InventoryConsoleFormatter.printHeader("Filter Menu");
        System.out.println("1. Low stock items");
        System.out.println("2. Top-rated items");
        System.out.println("3. Top K expensive items");
        System.out.println("4. Top K expensive items using heap");
        System.out.println("0. Back");

        int choice = readInt("Select a filter option: ");
        switch (choice) {
            case 1 -> {
                int threshold = readInt("Enter low stock threshold: ");
                InventoryConsoleFormatter.printHeader("Low Stock Items");
                InventoryConsoleFormatter.printItems(inventoryService.getLowStockItems(threshold));
                waitForEnter();
            }
            case 2 -> {
                double threshold = readDouble("Enter minimum rating threshold: ");
                InventoryConsoleFormatter.printHeader("Top-Rated Items");
                InventoryConsoleFormatter.printItems(inventoryService.getTopRatedItems(threshold));
                waitForEnter();
            }
            case 3 -> {
                int k = readInt("Enter K value: ");
                InventoryConsoleFormatter.printHeader("Top K Expensive Items");
                InventoryConsoleFormatter.printItems(inventoryService.getTopKExpensive(k));
                waitForEnter();
            }
            case 4 -> {
                int k = readInt("Enter K value: ");
                InventoryConsoleFormatter.printHeader("Top K Expensive Items Using Heap");
                InventoryConsoleFormatter.printItems(inventoryService.getTopKExpensiveUsingHeap(k));
                waitForEnter();
            }
            case 0 -> {
            }
            default -> {
                System.out.println("Invalid option. Please try again.");
                waitForEnter();
            }
        }
    }

    private void showSortMenu() {
        InventoryConsoleFormatter.printHeader("Sort Menu");
        System.out.println("1. Sort by price ascending");
        System.out.println("2. Sort by price descending");
        System.out.println("3. Sort by rating descending");
        System.out.println("4. Sort by quantity ascending");
        System.out.println("5. Sort by quantity descending");
        System.out.println("0. Back");

        int choice = readInt("Select a sort option: ");
        switch (choice) {
            case 1 -> InventoryConsoleFormatter.printItems(inventoryService.sortByPrice(true));
            case 2 -> InventoryConsoleFormatter.printItems(inventoryService.sortByPrice(false));
            case 3 -> InventoryConsoleFormatter.printItems(inventoryService.sortByRating());
            case 4 -> InventoryConsoleFormatter.printItems(inventoryService.sortByQuantity(true));
            case 5 -> InventoryConsoleFormatter.printItems(inventoryService.sortByQuantity(false));
            case 0 -> {
                return;
            }
            default -> System.out.println("Invalid option. Please try again.");
        }
        waitForEnter();
    }

    private void showAnalyticsMenu() {
        InventoryConsoleFormatter.printHeader("Analytics Menu");
        System.out.println("1. Total inventory value");
        System.out.println("2. Average price per category");
        System.out.println("3. Count items per category");
        System.out.println("4. Combined category analytics");
        System.out.println("0. Back");

        int choice = readInt("Select an analytics option: ");
        switch (choice) {
            case 1 -> {
                System.out.println("Total inventory value: "
                        + InventoryConsoleFormatter.formatCurrency(inventoryService.getTotalInventoryValue()));
                waitForEnter();
            }
            case 2 -> {
                InventoryConsoleFormatter.printAveragePricePerCategory(inventoryService.getAveragePricePerCategory());
                waitForEnter();
            }
            case 3 -> {
                InventoryConsoleFormatter.printCountPerCategory(inventoryService.getCountPerCategory());
                waitForEnter();
            }
            case 4 -> {
                InventoryConsoleFormatter.printCategoryAnalytics(inventoryService.getCategoryAnalytics());
                waitForEnter();
            }
            case 0 -> {
            }
            default -> {
                System.out.println("Invalid option. Please try again.");
                waitForEnter();
            }
        }
    }

    private void runBenchmark() {
        InventoryConsoleFormatter.printHeader("Benchmark Performance");
        int iterations = readInt("Enter iterations per operation: ");
        List<BenchmarkResult> results = inventoryService.benchmark(
                iterations,
                5,
                15,
                50.00,
                700.00,
                "desk",
                "electronics");
        InventoryConsoleFormatter.printBenchmarkResults(results);
        waitForEnter();
    }

    private void showConcurrentReadDemo() {
        InventoryConsoleFormatter.printHeader("Concurrent Read Demo");
        CompletableFuture<List<InventoryItem>> nameFuture = inventoryService.searchByNameAsync("desk");
        CompletableFuture<List<InventoryItem>> categoryFuture = inventoryService.filterByCategoryAsync("hardware");
        CompletableFuture<List<InventoryItem>> rangeFuture = inventoryService.getItemsInPriceRangeAsync(50.0, 400.0);
        CompletableFuture<List<CategoryAnalytics>> analyticsFuture = inventoryService.getCategoryAnalyticsAsync();

        CompletableFuture.allOf(nameFuture, categoryFuture, rangeFuture, analyticsFuture).join();

        System.out.println("Concurrent queries completed successfully.");
        System.out.println("Name matches: " + nameFuture.join().size());
        System.out.println("Hardware items: " + categoryFuture.join().size());
        System.out.println("Price range matches: " + rangeFuture.join().size());
        System.out.println("Category analytics rows: " + analyticsFuture.join().size());
        waitForEnter();
    }

    private int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                return Integer.parseInt(scanner.nextLine().trim());
            } catch (NumberFormatException exception) {
                System.out.println("Please enter a valid integer.");
            }
        }
    }

    private double readDouble(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                return Double.parseDouble(scanner.nextLine().trim());
            } catch (NumberFormatException exception) {
                System.out.println("Please enter a valid decimal number.");
            }
        }
    }

    private String readLine(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine();
    }

    private void waitForEnter() {
        System.out.println();
        System.out.print("Press Enter to continue...");
        scanner.nextLine();
    }
}
