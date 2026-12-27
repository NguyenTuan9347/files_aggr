package com._4uruna.file_agg.reader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.stream.Stream;

public class LinesReader implements FileReader {
    private static final String UTF8_BOM = "\uFEFF";
    
    @Override
    public Class<String> recordType() {
        return String.class;
    }

    @Override
    public Stream<String> read(Path filePath) throws IOException {
        Objects.requireNonNull(filePath, "filePath");

        return Files.lines(filePath, StandardCharsets.UTF_8)
                .map(LinesReader::stripBom);
    }

    private static String stripBom(String line) {
        return line.startsWith(UTF8_BOM) ? line.substring(1) : line;
    }
}