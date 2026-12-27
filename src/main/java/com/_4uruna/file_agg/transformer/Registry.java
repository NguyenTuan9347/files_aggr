package com._4uruna.file_agg.transformer;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import com._4uruna.file_agg.transformer.models.AggSpec;
import com._4uruna.file_agg.transformer.models.Route;

public class Registry {

    public final List<Route<?, ?>> routes;
    public final Map<String, AggSpec<?, ?>> specs;

    public Registry(List<Route<?, ?>> routes) {
        this.routes = List.copyOf(routes);
        this.specs = this.routes.stream()
                .flatMap(route -> route.aggs().stream())
                .collect(Collectors.toUnmodifiableMap(AggSpec::aggId, spec -> spec, (first, second) -> first));
    }

    /** Empty state for every spec, keyed by aggId. */
    public Map<String, Object> newStates() {
        Map<String, Object> states = new TreeMap<>();
        specs.forEach((id, spec) -> states.put(id, spec.init().get()));
        return states;
    }

    /** Sends one record through every matching route into the states. */
    @SuppressWarnings("unchecked")
    public <R> void accept(R record, Class<R> recordType, Map<String, Object> states) {
        for (Route<?, ?> route : routes) {
            if (route.inputType() == recordType) {
                apply((Route<R, ?>) route, record, states);
            }
        }
    }

    public void merge(Map<String, Object> into, Map<String, Object> from) {
        specs.forEach((id, spec) -> into.put(id, merge(spec, into.get(id), from.get(id))));
    }

    public static <R, T> void apply(Route<R, T> route, R record, Map<String, Object> states) {
        if (!route.useWhat().test(record)) {
            return;
        }
        T value = route.transform().apply(record);
        for (AggSpec<T, ?> spec : route.aggs()) {
            accumulate(spec, states.get(spec.aggId()), value);
        }
    }

    @SuppressWarnings("unchecked")
    public static <T, S> void accumulate(AggSpec<T, S> spec, Object state, T value) {
        spec.accumulate().accept((S) state, value);
    }

    @SuppressWarnings("unchecked")
    public static <S> S merge(AggSpec<?, S> spec, Object a, Object b) {
        return spec.merge().apply((S) a, (S) b);
    }
}