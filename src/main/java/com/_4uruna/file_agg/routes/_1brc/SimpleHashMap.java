package com._4uruna.file_agg.routes._1brc;

import java.util.Map;
import java.util.TreeMap;
import java.util.function.BiConsumer;

import com._4uruna.file_agg.routes._1brc.BillionRowsRoutes.Stats;

public class SimpleHashMap {
    private static final int SIZE = 1 << 15; 
    private final String[] keys = new String[SIZE];
    private final Stats[] values = new Stats[SIZE];

    Stats getOrCreate(String key) {
        int h = key.hashCode();
        int i = (h ^ (h >>> 16)) & (SIZE - 1); 
        while (keys[i] != null) {
            if (keys[i].equals(key)) return values[i];
            i = (i + 1) & (SIZE - 1);
        }
        keys[i] = key;
        return values[i] = new Stats();
    }

    void forEach(BiConsumer<String, Stats> action) {
        for (int i = 0; i < SIZE; i++) {
            if (keys[i] != null) action.accept(keys[i], values[i]);
        }
    }

    public Map<String, Stats> toSortedMap() {
        Map<String, Stats> sorted = new TreeMap<>();
        forEach(sorted::put);
        return sorted;
    }
}