package com._4uruna.file_agg.reader;

import java.io.IOException;
import java.nio.file.Path;
import java.util.stream.Stream;

public interface FileReader<R> {
    Class<R> recordType();
    Stream<R> read(Path path) throws IOException;
}
