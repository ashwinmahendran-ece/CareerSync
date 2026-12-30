package com.placement.tracker.config;

import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.lang.NonNull;
import org.springframework.lang.Nullable;

import java.util.*;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Bounded LRU + TTL CacheManager.
 * When a cache reaches maxEntriesPerCache, the least-recently-used entry is automatically evicted.
 */
public class BoundedLruCacheManager implements CacheManager {

    private final int maxEntriesPerCache;
    private final long ttlMillis;
    private final Map<String, BoundedLruCache> caches = new ConcurrentHashMap<>();

    public BoundedLruCacheManager(int maxEntriesPerCache, long ttlSeconds) {
        this.maxEntriesPerCache = Math.max(10, maxEntriesPerCache);
        this.ttlMillis = Math.max(10, ttlSeconds) * 1000L;
    }

    @Override
    @Nullable
    public Cache getCache(@NonNull String name) {
        return caches.computeIfAbsent(name, n -> new BoundedLruCache(n, maxEntriesPerCache, ttlMillis));
    }

    @Override
    @NonNull
    public Collection<String> getCacheNames() {
        return Collections.unmodifiableSet(caches.keySet());
    }

    public Map<String, Map<String, Object>> getCacheStats() {
        Map<String, Map<String, Object>> stats = new LinkedHashMap<>();
        caches.forEach((name, cache) -> stats.put(name, cache.stats()));
        return stats;
    }

    public void evictAllCaches() {
        caches.values().forEach(BoundedLruCache::clear);
    }

    public static final class BoundedLruCache implements Cache {
        private final String name;
        private final int maxEntries;
        private final long ttlMillis;
        private final ReentrantLock lock = new ReentrantLock();
        private final AtomicLong hits = new AtomicLong();
        private final AtomicLong misses = new AtomicLong();
        private final AtomicLong evictions = new AtomicLong();
        private final Map<Object, CacheEntry> store;

        public BoundedLruCache(String name, int maxEntries, long ttlMillis) {
            this.name = name;
            this.maxEntries = maxEntries;
            this.ttlMillis = ttlMillis;
            this.store = new LinkedHashMap<>(16, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<Object, CacheEntry> eldest) {
                    if (size() > BoundedLruCache.this.maxEntries) {
                        evictions.incrementAndGet();
                        return true;
                    }
                    return false;
                }
            };
        }

        @Override
        @NonNull
        public String getName() {
            return name;
        }

        @Override
        @NonNull
        public Object getNativeCache() {
            return store;
        }

        @Override
        @Nullable
        public ValueWrapper get(@NonNull Object key) {
            lock.lock();
            try {
                CacheEntry entry = store.get(key);
                if (entry == null) {
                    misses.incrementAndGet();
                    return null;
                }
                if (entry.isExpired(ttlMillis)) {
                    store.remove(key);
                    evictions.incrementAndGet();
                    misses.incrementAndGet();
                    return null;
                }
                hits.incrementAndGet();
                Object val = entry.value;
                return () -> val;
            } finally {
                lock.unlock();
            }
        }

        @Override
        @SuppressWarnings("unchecked")
        @Nullable
        public <T> T get(@NonNull Object key, @Nullable Class<T> type) {
            ValueWrapper wrapper = get(key);
            if (wrapper == null) return null;
            Object val = wrapper.get();
            if (type != null && val != null && !type.isInstance(val)) {
                throw new IllegalStateException("Cached value is not of expected type: " + type.getName());
            }
            return (T) val;
        }

        @Override
        @SuppressWarnings("unchecked")
        @Nullable
        public <T> T get(@NonNull Object key, @NonNull Callable<T> valueLoader) {
            ValueWrapper existing = get(key);
            if (existing != null) {
                return (T) existing.get();
            }
            lock.lock();
            try {
                CacheEntry entry = store.get(key);
                if (entry != null && !entry.isExpired(ttlMillis)) {
                    return (T) entry.value;
                }
                T value = valueLoader.call();
                store.put(key, new CacheEntry(value));
                return value;
            } catch (Exception ex) {
                throw new ValueRetrievalException(key, valueLoader, ex);
            } finally {
                lock.unlock();
            }
        }

        @Override
        public void put(@NonNull Object key, @Nullable Object value) {
            lock.lock();
            try {
                store.put(key, new CacheEntry(value));
            } finally {
                lock.unlock();
            }
        }

        @Override
        public void evict(@NonNull Object key) {
            lock.lock();
            try {
                store.remove(key);
            } finally {
                lock.unlock();
            }
        }

        @Override
        public void clear() {
            lock.lock();
            try {
                store.clear();
            } finally {
                lock.unlock();
            }
        }

        public Map<String, Object> stats() {
            lock.lock();
            try {
                return Map.of(
                        "size", store.size(),
                        "maxEntries", maxEntries,
                        "hits", hits.get(),
                        "misses", misses.get(),
                        "evictions", evictions.get()
                );
            } finally {
                lock.unlock();
            }
        }

        private record CacheEntry(Object value, long createdAt) {
            CacheEntry(Object value) {
                this(value, System.currentTimeMillis());
            }

            boolean isExpired(long ttlMillis) {
                return System.currentTimeMillis() - createdAt > ttlMillis;
            }
        }
    }
}
