package com._4uruna.file_agg.routes;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com._4uruna.file_agg.transformer.models.AggSpec;
import com._4uruna.file_agg.transformer.models.Route;
/* 
Source: https://github.com/gunnarmorling/1brc
Hamburg;12.0
Hamburg;12.0
Bulawayo;8.9
Palembang;38.8
St. John's;15.2
Cracow;12.6
Bridgetown;26.9
Istanbul;6.2
Roseau;34.4
Conakry;31.2
Istanbul;23.0
The task is to write a Java program which reads the file, calculates the min, mean, and max temperature value per weather station, and emits the results on stdout like this (i.e. sorted alphabetically by station name, and the result values per station in the format <min>/<mean>/<max>, rounded to one fractional digit):
{Abha=-23.0/18.0/59.2, Abidjan=-16.2/26.0/67.3, Abéché=-10.0/29.4/69.0, Accra=-10.1/26.4/66.4, Addis Ababa=-23.7/16.0/67.0, Adelaide=-27.8/17.3/58.5, ...}

It has 1 exact fraction then multiple it by 10 to get a correct int instead of retain the original specs float  
*/

public class BillionRowsRoutes {

    public record Measurement(String station, int tenths) {}

    public static final class Stats {
        public int min = Integer.MAX_VALUE;
        public int max = Integer.MIN_VALUE;
        public long sum;
        public long count;

        void add(int value) {
            min = Math.min(min, value);
            max = Math.max(max, value);
            sum += value;
            count++;
        }

        Stats merge(Stats other) {
            min = Math.min(min, other.min);
            max = Math.max(max, other.max);
            sum += other.sum;
            count += other.count;
            return this;
        }

        @Override
        public String toString() {
            double mean = Math.round((double) sum / count) / 10.0;
            return min / 10.0 + "/" + mean + "/" + max / 10.0;
        }
    }

    public static final AggSpec<Measurement, Map<String, Stats>> STATS = new AggSpec<>(
            "station.stats",
            TreeMap::new,
            (map, m) -> map.computeIfAbsent(m.station(), k -> new Stats()).add(m.tenths()),
            (a, b) -> {
                b.forEach((station, stats) -> a.merge(station, stats, Stats::merge));
                return a;
            }
    );

    public static final Route<String, Measurement> MEASUREMENTS = new Route<>(
            "1brc.measurements",
            String.class,
            line -> !line.isBlank() && !line.startsWith("#"),
            BillionRowsRoutes::parse,
            List.of(STATS)
    );

    public static List<Route<?, ?>> all() {
        return List.of(MEASUREMENTS);
    }

    static Measurement parse(String line) {
        int sep = line.indexOf(';');
        int value = 0;
        for (int i = sep + 1; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c >= '0' && c <= '9') value = value * 10 + (c - '0');
        }
        if (line.charAt(sep + 1) == '-') value = -value;
        return new Measurement(line.substring(0, sep), value);
    }
}
