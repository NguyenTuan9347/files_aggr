package com._4uruna.file_agg.transformer;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.stream.Collectors;

import com._4uruna.file_agg.routes.models.AggSpec;
import com._4uruna.file_agg.routes.models.Route;

public class Registry {

    private final Route<?, ?>[] routes;
    private final AggSpec<?, ?>[] specs;   // position = slot in the state array
    private final int[][] slots;           // slots[route][agg] -> position in specs

    public Registry(List<Route<?, ?>> routes) {
        this.routes = routes.toArray(Route<?, ?>[]::new);
        this.specs = routes.stream()
                .<AggSpec<?, ?>>flatMap(route -> route.aggs().stream())
                .collect(Collectors.toMap(AggSpec::aggId, spec -> spec,
                        (first, second) -> first, LinkedHashMap::new))
                .values()
                .toArray(AggSpec<?, ?>[]::new);
        this.slots = routes.stream()
                .map(route -> route.aggs().stream().mapToInt(spec -> slotOf(spec.aggId())).toArray())
                .toArray(int[][]::new);
    }

    private int slotOf(String aggId) {
        for (int i = 0; i < specs.length; i++) {
            if (specs[i].aggId().equals(aggId)) return i;
        }
        throw new IllegalArgumentException("Unknown aggId: " + aggId);
    }

    /** Empty state for every spec. */
    public Object[] newStates() {
        return Arrays.stream(specs).map(spec -> spec.init().get()).toArray();
    }

    /** Sends one record through every matching route into the states. */
    @SuppressWarnings("unchecked")
    public <R> void accept(R record, Class<R> recordType, Object[] states) {
        for (int i = 0; i < routes.length; i++) {
            if (routes[i].inputType() == recordType) {
                apply((Route<R, ?>) routes[i], slots[i], record, states);
            }
        }
    }

    public void merge(Object[] into, Object[] from) {
        for (int i = 0; i < specs.length; i++) {
            into[i] = merge(specs[i], into[i], from[i]);
        }
    }

    /** Typed access to one result. */
    @SuppressWarnings("unchecked")
    public <S> S stateOf(AggSpec<?, S> spec, Object[] states) {
        return (S) states[slotOf(spec.aggId())];
    }

    private static <R, T> void apply(Route<R, T> route, int[] slots, R record, Object[] states) {
        if (!route.useWhat().test(record)) {
            return;
        }
        T value = route.transform().apply(record);
        int j = 0;
        for (AggSpec<T, ?> spec : route.aggs()) {
            accumulate(spec, states[slots[j++]], value);
        }
    }

    @SuppressWarnings("unchecked")
    private static <T, S> void accumulate(AggSpec<T, S> spec, Object state, T value) {
        spec.accumulate().accept((S) state, value);
    }

    @SuppressWarnings("unchecked")
    private static <S> S merge(AggSpec<?, S> spec, Object a, Object b) {
        return spec.merge().apply((S) a, (S) b);
    }
}