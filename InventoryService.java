import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

public final class InventoryService implements AutoCloseable {
    private static final double EPSILON = 0.000001d;
    private static final int DEFAULT_CACHE_CAPACITY = 128;
    private static final AtomicInteger THREAD_COUNTER = new AtomicInteger(1);

    private final List<InventoryItem> items;
    private final Map<Integer, InventoryItem> itemById;
    private final Map<String, List<InventoryItem>> itemsByCategory;
    private final List<InventoryItem> itemsSortedByPriceAsc;
    private final List<InventoryItem> itemsSortedByPriceDesc;
    private final List<InventoryItem> itemsSortedByRatingDesc;
    private final List<InventoryItem> itemsSortedByQuantityAsc;
    private final List<InventoryItem> itemsSortedByQuantityDesc;
    private final Map<String, Double> averagePricePerCategory;
    private final Map<String, Long> countPerCategory;
    private final List<CategoryAnalytics> categoryAnalytics;
    private final double totalInventoryValue;
    private final LruCache<String, List<InventoryItem>> queryCache;
    private final ExecutorService executorService;

    public InventoryService(List<InventoryItem> sourceItems) {
        this(sourceItems, DEFAULT_CACHE_CAPACITY, Math.max(2, Runtime.getRuntime().availableProcessors()));
    }

    public InventoryService(List<InventoryItem> sourceItems, int cacheCapacity, int threadPoolSize) {
        if (sourceItems == null || sourceItems.isEmpty()) {
            throw new IllegalArgumentException("sourceItems must not be null or empty");
        }
        if (threadPoolSize <= 0) {
            throw new IllegalArgumentException("threadPoolSize must be positive");
        }

        this.items = List.copyOf(sourceItems);
        this.itemById = buildItemById(sourceItems);
        this.itemsByCategory = buildItemsByCategory(sourceItems);
        this.itemsSortedByPriceAsc = sourceItems.stream()
                .sorted(InventoryComparators.BY_PRICE_ASC)
                .toList();
        this.itemsSortedByPriceDesc = List.copyOf(reverse(itemsSortedByPriceAsc));
        this.itemsSortedByRatingDesc = sourceItems.stream()
                .sorted(InventoryComparators.BY_RATING_DESC)
                .toList();
        this.itemsSortedByQuantityAsc = sourceItems.stream()
                .sorted(InventoryComparators.BY_QUANTITY_ASC)
                .toList();
        this.itemsSortedByQuantityDesc = List.copyOf(reverse(itemsSortedByQuantityAsc));
        this.averagePricePerCategory = Collections.unmodifiableMap(buildAveragePricePerCategory(sourceItems));
        this.countPerCategory = Collections.unmodifiableMap(buildCountPerCategory(sourceItems));
        this.categoryAnalytics = averagePricePerCategory.entrySet().stream()
                .map(entry -> new CategoryAnalytics(
                        entry.getKey(),
                        entry.getValue(),
                        countPerCategory.getOrDefault(entry.getKey(), 0L)))
                .toList();
        this.totalInventoryValue = sourceItems.stream().mapToDouble(InventoryItem::inventoryValue).sum();
        this.queryCache = new LruCache<>(cacheCapacity);
        this.executorService = Executors.newFixedThreadPool(threadPoolSize, inventoryThreadFactory());
    }

    public List<InventoryItem> getAllItems() {
        return items;
    }

    public Optional<InventoryItem> findById(int id) {
        return Optional.ofNullable(itemById.get(id));
    }

    public List<InventoryItem> searchByName(String name) {
        String searchTerm = normalize(name);
        if (searchTerm.isEmpty()) {
            return items;
        }
        return cached("name:" + searchTerm, () -> items.stream()
                .filter(item -> item.getName().toLowerCase().contains(searchTerm))
                .sorted(InventoryComparators.BY_NAME)
                .toList());
    }

    public List<InventoryItem> filterByCategory(String category) {
        String normalizedCategory = normalize(category);
        if (normalizedCategory.isEmpty()) {
            return items;
        }
        return cached("category:" + normalizedCategory,
                () -> itemsByCategory.getOrDefault(normalizedCategory, List.of()));
    }

    public List<InventoryItem> getItemsInPriceRange(double min, double max) {
        validatePriceRange(min, max);
        return cached(String.format("range:%.2f:%.2f", min, max), () -> {
            int start = lowerBound(min);
            int end = upperBound(max);
            if (start >= end) {
                return List.of();
            }
            return List.copyOf(itemsSortedByPriceAsc.subList(start, end));
        });
    }

    public List<InventoryItem> getLowStockItems(int threshold) {
        return cached("lowStock:" + threshold, () -> itemsSortedByQuantityAsc.stream()
                .takeWhile(item -> item.getQuantity() < threshold)
                .toList());
    }

    public List<InventoryItem> getTopRatedItems(double threshold) {
        return cached("topRated:" + threshold, () -> itemsSortedByRatingDesc.stream()
                .takeWhile(item -> item.getRating() > threshold)
                .toList());
    }

    public List<InventoryItem> getTopKExpensive(int k) {
        if (k <= 0) {
            return List.of();
        }
        if (k >= itemsSortedByPriceDesc.size()) {
            return itemsSortedByPriceDesc;
        }
        return List.copyOf(itemsSortedByPriceDesc.subList(0, k));
    }

    public List<InventoryItem> getTopKExpensiveUsingHeap(int k) {
        if (k <= 0) {
            return List.of();
        }

        PriorityQueue<InventoryItem> minHeap = new PriorityQueue<>(k, InventoryComparators.BY_PRICE_ASC);
        for (InventoryItem item : items) {
            if (minHeap.size() < k) {
                minHeap.offer(item);
            } else if (InventoryComparators.BY_PRICE_ASC.compare(item, minHeap.peek()) > 0) {
                minHeap.poll();
                minHeap.offer(item);
            }
        }

        List<InventoryItem> result = new ArrayList<>(minHeap);
        result.sort(InventoryComparators.BY_PRICE_DESC);
        return List.copyOf(result);
    }

    public List<InventoryItem> sortByPrice(boolean ascending) {
        return ascending ? itemsSortedByPriceAsc : itemsSortedByPriceDesc;
    }

    public List<InventoryItem> sortByRating() {
        return itemsSortedByRatingDesc;
    }

    public List<InventoryItem> sortByQuantity(boolean ascending) {
        return ascending ? itemsSortedByQuantityAsc : itemsSortedByQuantityDesc;
    }

    public double getTotalInventoryValue() {
        return totalInventoryValue;
    }

    public Map<String, Double> getAveragePricePerCategory() {
        return averagePricePerCategory;
    }

    public Map<String, Long> getCountPerCategory() {
        return countPerCategory;
    }

    public List<CategoryAnalytics> getCategoryAnalytics() {
        return categoryAnalytics;
    }

    public Optional<InventoryItem> binarySearchByExactPrice(double targetPrice) {
        int left = 0;
        int right = itemsSortedByPriceAsc.size() - 1;

        while (left <= right) {
            int mid = left + (right - left) / 2;
            InventoryItem midItem = itemsSortedByPriceAsc.get(mid);
            int comparison = Double.compare(midItem.getPrice(), targetPrice);

            if (comparison == 0 || Math.abs(midItem.getPrice() - targetPrice) < EPSILON) {
                return Optional.of(midItem);
            }
            if (comparison < 0) {
                left = mid + 1;
            } else {
                right = mid - 1;
            }
        }

        return Optional.empty();
    }

    public Map<String, List<InventoryItem>> getSortedCategoryView() {
        Map<String, List<InventoryItem>> sortedView = new TreeMap<>();
        sortedView.putAll(itemsByCategory);
        return Collections.unmodifiableMap(sortedView);
    }

    public CompletableFuture<List<InventoryItem>> searchByNameAsync(String name) {
        return CompletableFuture.supplyAsync(() -> searchByName(name), executorService);
    }

    public CompletableFuture<List<InventoryItem>> filterByCategoryAsync(String category) {
        return CompletableFuture.supplyAsync(() -> filterByCategory(category), executorService);
    }

    public CompletableFuture<List<InventoryItem>> getItemsInPriceRangeAsync(double min, double max) {
        return CompletableFuture.supplyAsync(() -> getItemsInPriceRange(min, max), executorService);
    }

    public CompletableFuture<List<CategoryAnalytics>> getCategoryAnalyticsAsync() {
        return CompletableFuture.supplyAsync(this::getCategoryAnalytics, executorService);
    }

    public List<BenchmarkResult> benchmark(int iterations, int topK, int lowStockThreshold, double minPrice,
            double maxPrice, String nameSearch, String categorySearch) {
        if (iterations <= 0) {
            throw new IllegalArgumentException("iterations must be positive");
        }

        List<BenchmarkResult> results = new ArrayList<>();
        results.add(measure("searchByName", iterations, () -> searchByName(nameSearch)));
        results.add(measure("filterByCategory", iterations, () -> filterByCategory(categorySearch)));
        results.add(measure("getItemsInPriceRange", iterations, () -> getItemsInPriceRange(minPrice, maxPrice)));
        results.add(measure("getLowStockItems", iterations, () -> getLowStockItems(lowStockThreshold)));
        results.add(measure("sortByPriceDesc", iterations, () -> sortByPrice(false)));
        results.add(measure("getTopKExpensive", iterations, () -> getTopKExpensive(topK)));
        results.add(measure("getTopKExpensiveUsingHeap", iterations, () -> getTopKExpensiveUsingHeap(topK)));
        results.add(measure("categoryAnalytics", iterations, this::getCategoryAnalytics));
        results.add(measureConcurrent("concurrentReadBundle", iterations, () -> runConcurrentReadBundle(
                nameSearch, categorySearch, minPrice, maxPrice, topK)));
        return List.copyOf(results);
    }

    @Override
    public void close() {
        executorService.shutdown();
    }

    private void runConcurrentReadBundle(String nameSearch, String categorySearch, double minPrice, double maxPrice,
            int topK) {
        CompletableFuture<List<InventoryItem>> nameFuture = searchByNameAsync(nameSearch);
        CompletableFuture<List<InventoryItem>> categoryFuture = filterByCategoryAsync(categorySearch);
        CompletableFuture<List<InventoryItem>> rangeFuture = getItemsInPriceRangeAsync(minPrice, maxPrice);
        CompletableFuture<List<CategoryAnalytics>> analyticsFuture = getCategoryAnalyticsAsync();
        CompletableFuture<List<InventoryItem>> topKFuture =
                CompletableFuture.supplyAsync(() -> getTopKExpensive(topK), executorService);

        CompletableFuture.allOf(nameFuture, categoryFuture, rangeFuture, analyticsFuture, topKFuture).join();
    }

    private BenchmarkResult measure(String operation, int iterations, Runnable runnable) {
        long total = 0L;
        long min = Long.MAX_VALUE;
        long max = Long.MIN_VALUE;

        for (int i = 0; i < iterations; i++) {
            long start = System.nanoTime();
            runnable.run();
            long elapsed = System.nanoTime() - start;
            total += elapsed;
            min = Math.min(min, elapsed);
            max = Math.max(max, elapsed);
        }

        return new BenchmarkResult(operation, iterations, total / iterations, min, max);
    }

    private BenchmarkResult measureConcurrent(String operation, int iterations, Runnable runnable) {
        return measure(operation, iterations, runnable);
    }

    private List<InventoryItem> cached(String key, QuerySupplier supplier) {
        return queryCache.getOrCompute(key, () -> List.copyOf(supplier.get()));
    }

    private Map<Integer, InventoryItem> buildItemById(List<InventoryItem> sourceItems) {
        Map<Integer, InventoryItem> map = new HashMap<>();
        for (InventoryItem item : sourceItems) {
            InventoryItem previous = map.putIfAbsent(item.getId(), item);
            if (previous != null) {
                throw new IllegalArgumentException("Duplicate item id found: " + item.getId());
            }
        }
        return Collections.unmodifiableMap(map);
    }

    private Map<String, List<InventoryItem>> buildItemsByCategory(List<InventoryItem> sourceItems) {
        Map<String, List<InventoryItem>> grouped = sourceItems.stream()
                .collect(Collectors.groupingBy(
                        item -> normalize(item.getCategory()),
                        Collectors.collectingAndThen(Collectors.toList(), List::copyOf)));
        return Collections.unmodifiableMap(grouped);
    }

    private Map<String, Double> buildAveragePricePerCategory(List<InventoryItem> sourceItems) {
        return sourceItems.stream().collect(Collectors.groupingBy(
                InventoryItem::getCategory,
                TreeMap::new,
                Collectors.averagingDouble(InventoryItem::getPrice)));
    }

    private Map<String, Long> buildCountPerCategory(List<InventoryItem> sourceItems) {
        return sourceItems.stream().collect(Collectors.groupingBy(
                InventoryItem::getCategory,
                TreeMap::new,
                Collectors.counting()));
    }

    private int lowerBound(double minPrice) {
        int left = 0;
        int right = itemsSortedByPriceAsc.size();
        while (left < right) {
            int mid = left + (right - left) / 2;
            if (itemsSortedByPriceAsc.get(mid).getPrice() < minPrice) {
                left = mid + 1;
            } else {
                right = mid;
            }
        }
        return left;
    }

    private int upperBound(double maxPrice) {
        int left = 0;
        int right = itemsSortedByPriceAsc.size();
        while (left < right) {
            int mid = left + (right - left) / 2;
            if (itemsSortedByPriceAsc.get(mid).getPrice() <= maxPrice) {
                left = mid + 1;
            } else {
                right = mid;
            }
        }
        return left;
    }

    private void validatePriceRange(double min, double max) {
        if (min < 0 || max < 0) {
            throw new IllegalArgumentException("Price range must not be negative");
        }
        if (min > max) {
            throw new IllegalArgumentException("Minimum price must not exceed maximum price");
        }
    }

    private String normalize(String input) {
        return input == null ? "" : input.trim().toLowerCase();
    }

    private List<InventoryItem> reverse(List<InventoryItem> source) {
        List<InventoryItem> reversed = new ArrayList<>(source);
        Collections.reverse(reversed);
        return reversed;
    }

    private ThreadFactory inventoryThreadFactory() {
        return runnable -> {
            Thread thread = new Thread(runnable);
            thread.setName("inventory-reader-" + THREAD_COUNTER.getAndIncrement());
            thread.setDaemon(true);
            return thread;
        };
    }

    @FunctionalInterface
    private interface QuerySupplier {
        List<InventoryItem> get();
    }
}
