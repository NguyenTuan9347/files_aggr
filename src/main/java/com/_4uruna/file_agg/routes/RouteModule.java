package com._4uruna.file_agg.routes;

import java.util.List;

import com._4uruna.file_agg.routes.models.Route;

/** A set of routes for one kind of job. */
public interface RouteModule {
    /**
     * Filters and transforms must be thread-safe: no shared mutable fields.
     * Aggregation state comes only from AggSpec.init().
     * merge must give the same totals however the file is split.
     */
    List<Route<?, ?>> routes();
}