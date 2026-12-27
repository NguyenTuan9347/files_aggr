package com._4uruna.file_agg;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import com._4uruna.file_agg.reader.FileFactory;
import com._4uruna.file_agg.reader.FileReader;
import com._4uruna.file_agg.routes.BillionRowsRoutes;
import com._4uruna.file_agg.transformer.Registry;

public class Conductor {

    public final FileFactory files = new FileFactory();
    public final Registry registry = new Registry(BillionRowsRoutes.all());

    public static void main(String[] args) throws IOException {
        if (args.length != 1 || !Files.isDirectory(Path.of(args[0]))) {
            System.err.println("usage: Conductor <directory>");
            System.exit(2);
        }
        new Conductor().run(Path.of(args[0])).values().forEach(System.out::println);
    }

    Map<String, Object> run(Path dir) throws IOException {
        List<Path> paths;
        try (Stream<Path> walk = Files.walk(dir)) {
            paths = walk.filter(Files::isRegularFile).toList();
        }

        return paths.parallelStream()
                .flatMap(path -> files.forPath(path).stream().map(reader -> process(reader, path)))
                .collect(
                    () -> registry.newStates(),
                    (total, fileResult) -> registry.merge(total, fileResult),
                    (total1, total2) -> registry.merge(total1, total2)
                );
    }

    public <R> Map<String, Object> process(FileReader<R> reader, Path path) {
        Map<String, Object> states = registry.newStates();
        try (Stream<R> records = reader.read(path)) {
            records.forEach(r -> registry.accept(r, reader.recordType(), states));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return states;
    }
}