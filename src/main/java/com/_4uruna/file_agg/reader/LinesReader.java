package com._4uruna.file_agg.reader;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.channels.Channels;
import java.nio.channels.FileChannel;
import java.nio.channels.ReadableByteChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

public class LinesReader implements FileReader {
    public  static final String UTF8_BOM = "\uFEFF";
    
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

    @Override
    public List<Stream<String>> readSplits(Path path, int parts) throws IOException {
        List<Stream<String>> splits = new ArrayList<>();
        try (FileChannel ch = FileChannel.open(path)) {
            long size = ch.size(), start = 0;
            for (int i = 1; i <= parts; i++) {
                long end = i == parts ? size : nextLineStart(ch, Math.max(start, size / parts * i));
                splits.add(range(path, start, end));
                start = end;
            }
        }
        return splits;
    }

    public  static long nextLineStart(FileChannel ch, long pos) throws IOException {
        ByteBuffer buf = ByteBuffer.allocate(4096);
        while (ch.read(buf.clear(), pos) > 0) {
            buf.flip();
            while (buf.hasRemaining()) {
                pos++;
                if (buf.get() == '\n') return pos;
            }
        }
        return pos;
    }

    public  static Stream<String> range(Path path, long start, long end) throws IOException {
        FileChannel ch = FileChannel.open(path).position(start);
        ReadableByteChannel limited = new ReadableByteChannel() {
            public int read(ByteBuffer dst) throws IOException {
                long left = end - ch.position();
                if (left <= 0) return -1;
                int oldLimit = dst.limit();
                dst.limit(dst.position() + (int) Math.min(dst.remaining(), left));
                try {
                    return ch.read(dst);
                } finally {
                    dst.limit(oldLimit);
                }
            }
            public boolean isOpen() { return ch.isOpen(); }
            public void close() throws IOException { ch.close(); }
        };
        var reader = new BufferedReader(
                Channels.newReader(limited, StandardCharsets.UTF_8.newDecoder(), -1));

        if (start == 0) {
            reader.mark(1);
            if (reader.read() != '\uFEFF') {
                reader.reset();
            }
        }

        return reader.lines() 
                .onClose(() -> {
                    try { reader.close(); }
                    catch (IOException e) { throw new UncheckedIOException(e); }
                });
    }

    public static String stripBom(String line) {
        return !line.isEmpty() && line.charAt(0) == '\uFEFF' ? line.substring(1) : line;
    }
}