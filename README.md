# Read-Only Inventory Management System

## Overview

This project is a pure Java 17, read-only Inventory Management System designed for fast in-memory querying.
It uses precomputed indexes, immutable sorted views, an LRU cache, manual binary search, and `ExecutorService`
for concurrent read execution.

Compile and run with:

```bash
javac *.java
java Main
```

## Refactoring Highlights

- Improved time complexity for repeated sort and analytics operations by precomputing immutable views at startup
- Added a thread-safe LRU cache for repeated read queries
- Added concurrency support with `ExecutorService` and `CompletableFuture`
- Added built-in benchmarking from the CLI

## Project Structure

- `Main.java` - CLI entry point, menus, benchmark runner, concurrent read demo
- `InventoryService.java` - precomputed indexes, cache integration, async reads, benchmark support
- `LruCache.java` - synchronized access-order LRU cache
- `BenchmarkResult.java` - Java 17 record for benchmark reporting
- `InventoryItem.java` - immutable domain model
- `InventoryComparators.java` - reusable comparator implementations
- `InventoryDataLoader.java` - hardcoded sample dataset
- `InventoryConsoleFormatter.java` - table-based console output
- `CategoryAnalytics.java` - analytics DTO as a record

## Performance Improvements

### Precomputed Immutable Views

The service now builds these once at startup:

- `itemsSortedByPriceAsc`
- `itemsSortedByPriceDesc`
- `itemsSortedByRatingDesc`
- `itemsSortedByQuantityAsc`
- `itemsSortedByQuantityDesc`
- average price per category
- count per category
- combined category analytics
- total inventory value

This shifts work to initialization and makes repeated reads much faster.

### LRU Cache

Repeated query results are stored in a custom synchronized LRU cache:

- access-order `LinkedHashMap`
- bounded capacity
- automatic oldest-entry eviction

Cached operations include:

- name search
- category filter
- price range search
- low-stock filter
- top-rated filter

### Concurrency

Concurrent read support is implemented with:

- `ExecutorService`
- `CompletableFuture`
- async wrappers for common read queries

This allows multiple read-only operations to be executed safely in parallel because the data structures are immutable
after startup.

## Algorithms Used

### Binary Search

- exact price search: manual binary search
- price range search: lower-bound and upper-bound binary search

Time complexity:

- exact search: `O(log n)`
- range search: `O(log n + m)`

### Top K Expensive Items

Two variants are included:

- optimized precomputed sorted-list version: `O(k)`
- heap version with `PriorityQueue`: `O(n log k)`

### Grouping with Maps

- `HashMap` for id lookup
- grouped category map for category filtering
- `TreeMap` for sorted category analytics output

## Time Complexity Summary

### Initialization

- Build id index: `O(n)`
- Build category grouping: `O(n)`
- Build sorted views: `O(n log n)`
- Precompute aggregates: `O(n log c)`

### Query Operations

- `getAllItems()` -> `O(1)`
- `findById(id)` -> `O(1)` average
- `searchByName(name)` -> `O(n)` on miss, near `O(1)` cache hit excluding output size
- `filterByCategory(category)` -> `O(1)` average excluding output size
- `getItemsInPriceRange(min, max)` -> `O(log n + m)`
- `binarySearchByExactPrice(price)` -> `O(log n)`
- `getLowStockItems(threshold)` -> `O(p)` where `p` is matching prefix length on miss, near `O(1)` on cache hit
- `getTopRatedItems(threshold)` -> `O(p)` where `p` is matching prefix length on miss, near `O(1)` on cache hit
- `sortByPrice(...)` -> `O(1)`
- `sortByRating()` -> `O(1)`
- `sortByQuantity(...)` -> `O(1)`
- `getTopKExpensive(k)` -> `O(k)`
- `getTopKExpensiveUsingHeap(k)` -> `O(n log k)`
- `getTotalInventoryValue()` -> `O(1)`
- `getAveragePricePerCategory()` -> `O(1)`
- `getCountPerCategory()` -> `O(1)`
- `getCategoryAnalytics()` -> `O(1)`

`n` = total items, `m` = range result size, `p` = number of leading matches in pre-sorted filtered traversal, `c` = category count.

## CLI Options

1. View all items
2. Search
3. Filter
4. Sort
5. Analytics
6. Benchmark performance
7. Concurrent read demo
0. Exit

## Benchmarking

The benchmark option measures average, min, and max execution time for:

- name search
- category filter
- price range query
- low stock query
- sort by price descending
- Top K expensive
- Top K expensive using heap
- category analytics
- concurrent read bundle

The results are displayed in milliseconds directly in the console.

## Notes

- No frameworks are used.
- No external dependencies are required.
- All code remains in the default package so `javac *.java` works directly.
