package com._4uruna.file_agg.reader;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

public interface FileReader<R> {
    Class<R> recordType();
    Stream<R> read(Path path) throws IOException;

    default List<Stream<R>> readSplits(Path path, int parts) throws IOException {
        return List.of(read(path));
    }
}
