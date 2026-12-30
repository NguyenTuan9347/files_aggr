package com._4uruna.file_agg.reader;

import java.nio.file.Path;
import java.util.Locale;
import java.util.Optional;

import com._4uruna.file_agg.reader.models.Line;

public class FileFactory {
    private final FileReader<Line> lineReader = new LinesReader();

    public Optional<FileReader<?>> forPath(Path path) {
        String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        if (name.endsWith(".txt") || name.endsWith(".csv") || name.endsWith(".json")) {
            return Optional.of(lineReader);
        }
        return Optional.empty();
    }
}