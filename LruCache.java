import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

public final class LruCache<K, V> {
    private final int capacity;
    private final Map<K, V> cache;

    public LruCache(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity must be positive");
        }
        this.capacity = capacity;
        this.cache = new LinkedHashMap<>(capacity, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
                return size() > LruCache.this.capacity;
            }
        };
    }

    public synchronized V getOrCompute(K key, Supplier<V> supplier) {
        V value = cache.get(key);
        if (value != null) {
            return value;
        }
        V computed = supplier.get();
        cache.put(key, computed);
        return computed;
    }

    public synchronized int size() {
        return cache.size();
    }
}
