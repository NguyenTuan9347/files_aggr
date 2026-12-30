package com._4uruna.file_agg.routes._1brc;

import java.util.List;

import com._4uruna.file_agg.reader.models.Line;
import com._4uruna.file_agg.routes.RouteModule;
import com._4uruna.file_agg.routes.models.AggSpec;
import com._4uruna.file_agg.routes.models.Route;

public final class BillionRowsRoutes implements RouteModule {

    public static final class Stats {
        private int min = Integer.MAX_VALUE;
        private int max = Integer.MIN_VALUE;
        private long sum, count;

        void add(int tenths) {
            min = Math.min(min, tenths);
            max = Math.max(max, tenths);
            sum += tenths;
            count++;
        }

        void merge(Stats other) {
            min = Math.min(min, other.min);
            max = Math.max(max, other.max);
            sum += other.sum;
            count += other.count;
        }

        @Override
        public String toString() {
            double mean = Math.round((double) sum / count) / 10.0;
            return min / 10.0 + "/" + mean + "/" + max / 10.0;
        }
    }

    public static final AggSpec<Line, ByteKeyMap<Stats>> STATS = new AggSpec<>(
            "station.stats",
            () -> new ByteKeyMap<>(Stats::new),
            BillionRowsRoutes::addLine,
            (a, b) -> {
                a.merge(b, Stats::merge);
                return a;
            });

    public static final Route<Line, Line> MEASUREMENTS = new Route<>(
            "1brc.measurements",
            Line.class,
            l -> l.end > l.start && l.buf[l.start] != '#',
            l -> l,
            List.of(STATS));

    @Override
    public List<Route<?, ?>> routes() {
        return all();
    }

    public static List<Route<?, ?>> all() {
        return List.of(MEASUREMENTS);
    }

    private static void addLine(ByteKeyMap<Stats> table, Line line) {
        byte[] b = line.buf;
        int i = line.start, hash = 0;
        while (b[i] != ';') hash = 31 * hash + b[i++];
        int nameLength = i - line.start;

        int value = 0;
        boolean negative = false;
        for (i++; i < line.end; i++) {
            if (b[i] == '-') negative = true;
            else if (b[i] >= '0' && b[i] <= '9') value = value * 10 + (b[i] - '0');
        }
        table.get(b, line.start, nameLength, hash).add(negative ? -value : value);
    }
}