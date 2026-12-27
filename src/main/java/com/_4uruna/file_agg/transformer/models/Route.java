package com._4uruna.file_agg.transformer.models;

import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

public record Route<R, T>(
        String routeId,
        Class<R> inputType,
        Predicate<R>useWhat,
        Function<R, T> transform,
        List<AggSpec<T, ?>> aggs
) {}