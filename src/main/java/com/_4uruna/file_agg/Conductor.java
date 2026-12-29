package com._4uruna.file_agg;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Stream;

import com._4uruna.file_agg.reader.FileFactory;
import com._4uruna.file_agg.reader.FileReader;
import com._4uruna.file_agg.routes._1brc.BillionRowsRoutes;
import com._4uruna.file_agg.transformer.Registry;

public class Conductor {

    public final FileFactory files = new FileFactory();
    public final Registry registry = new Registry(BillionRowsRoutes.all());

    public static void main(String[] args) throws IOException {
        if (args.length != 1 || !Files.isDirectory(Path.of(args[0]))) {
            System.err.println("usage: Conductor <directory>");
            System.exit(2);
        }
        Conductor conductor = new Conductor();
        Object[] result = conductor.run(Path.of(args[0]));
        var stats = conductor.registry.stateOf(BillionRowsRoutes.STATS, result);
        System.out.println(new TreeMap<>(stats));
    }

    Object[] run(Path dir) throws IOException {
        List<Path> paths;
        try (Stream<Path> walk = Files.walk(dir)) {
            paths = walk.filter(Files::isRegularFile).toList();
        }

        Object[] total = registry.newStates();
        for (Path path : paths) {
            for (var reader : files.forPath(path).stream().toList()) {
                registry.merge(total, process(reader, path));
            }
        }
        return total;
    }

    public <R> Object[] process(FileReader<R> reader, Path path) {
        int n = 4; // Should have make it a dynamic stuff like Runtime processing, but to make it consistent during testing fixed it by 4
        try (var pool = Executors.newFixedThreadPool(n)) {
            List<Future<Object[]>> futures = new ArrayList<>();

            for (Stream<R> split : reader.readSplits(path, n)) {
                futures.add(pool.submit(() -> {
                    Object[] local = registry.newStates();
                    try (split) {
                        split.forEach(r -> registry.accept(r, reader.recordType(), local));
                    }
                    return local;
                }));
            }

            Object[] result = registry.newStates();
            for (var future : futures) {
                registry.merge(result, future.get());
            }
            return result;
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read " + path, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while processing " + path, e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("Failed to process " + path, e.getCause());
        }
    }
}