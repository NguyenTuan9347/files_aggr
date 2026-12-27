# File Aggregator

**Goal:** a practice project to refresh Java skills.

## Core Definitions

| Symbol | Meaning |
|---|---|
| `R` | Input record produced by a reader (a line, a CSV row, an XML element) |
| `T` | Typed value that a route maps a record to |
| `S` | Partial aggregation state |

### FileReader

Frames one file format into records.

```java
public interface FileReader<R> {
    Class<R> recordType();
    Stream<R> read(Path path) throws IOException;
}
```

### AggSpec

Defines one aggregation: how state is created, updated and combined.

```java
public record AggSpec<T, S>(
        String aggId,
        Supplier<S> init,
        BiConsumer<S, T> accumulate,
        BinaryOperator<S> merge
) {}
```

- `aggId` is unique. Routes may share the same `AggSpec` instance, but two different specs with one id fail at startup.
- `init` returns a new, empty state on every call.
- `merge` may change and return its first argument. It is associative, and merging with an empty state changes nothing.
- A missing key in one partial state counts as absent, not as an error.

### Route

Selects records and maps them into one or more aggregations.

```java
public record Route<R, T>(
        String routeId,
        Class<R> inputType,
        Predicate<R> useWhat,
        Function<R, T> transform,
        List<AggSpec<T, ?>> aggs
) {}
```

- A route sees a record only if `inputType` matches the reader's `recordType()`.
- Every route whose `useWhat` returns `true` receives the record.
- `useWhat` and `transform` are stateless and thread-safe.

### Registry

Holds the routes. For each record it applies the matching routes to a local bag (`aggId -> state`), and it merges bags using each `AggSpec`'s own `merge`.


### TO DO
- Need to speed up the aggrator, currently it parallel by the files which is not ideal if the files is a FAT file like 1 billions line of text