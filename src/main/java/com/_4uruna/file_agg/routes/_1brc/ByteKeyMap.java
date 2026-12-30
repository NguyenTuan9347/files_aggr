package com._4uruna.file_agg.routes._1brc;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

/** Map from a slice of bytes to a value. Not thread-safe. */
public final class ByteKeyMap<V> {
    private record Entry<V>(byte[] key, int hash, V value) {}

    private final Supplier<V> factory;
    private Entry<V>[] entries = newArray(1 << 10);
    private int size;

    public ByteKeyMap(Supplier<V> factory) {
        this.factory = factory;
    }

    /** Returns the value for b[off, off + len), creating it if new. */
    public V get(byte[] b, int off, int len, int hash) {
        int mask = entries.length - 1;
        int i = (hash ^ (hash >>> 16)) & mask;
        for (Entry<V> e; (e = entries[i]) != null; i = (i + 1) & mask) {
            if (e.hash == hash && Arrays.equals(e.key, 0, e.key.length, b, off, off + len)) {
                return e.value;
            }
        }
        V value = factory.get();
        entries[i] = new Entry<>(Arrays.copyOfRange(b, off, off + len), hash, value);
        if (++size > entries.length / 2) grow();
        return value;
    }

    public void merge(ByteKeyMap<V> other, BiConsumer<V, V> combine) {
        for (Entry<V> e : other.entries) {
            if (e != null) combine.accept(get(e.key, 0, e.key.length, e.hash), e.value);
        }
    }

    public Map<String, V> toSortedMap() {
        Map<String, V> sorted = new TreeMap<>();
        for (Entry<V> e : entries) {
            if (e != null) sorted.put(new String(e.key, StandardCharsets.UTF_8), e.value);
        }
        return sorted;
    }

    private void grow() {
        Entry<V>[] old = entries;
        entries = newArray(old.length * 2);
        int mask = entries.length - 1;
        for (Entry<V> e : old) {
            if (e == null) continue;
            int i = (e.hash ^ (e.hash >>> 16)) & mask;
            while (entries[i] != null) i = (i + 1) & mask;
            entries[i] = e;
        }
    }

    @SuppressWarnings("unchecked")
    private static <V> Entry<V>[] newArray(int length) {
        return (Entry<V>[]) new Entry<?>[length];
    }
}