package com._4uruna.file_agg.transformer.models;

import java.util.function.BiConsumer;
import java.util.function.BinaryOperator;
import java.util.function.Supplier;

public record AggSpec<T, S>(
        String aggId,
        Supplier<S> init,
        BiConsumer<S, T> accumulate,
        BinaryOperator<S> merge
) {}