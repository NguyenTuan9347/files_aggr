package com._4uruna.file_agg.reader;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import com._4uruna.file_agg.reader.models.Line;

public class LinesReader implements FileReader<Line> {

    @Override
    public Class<Line> recordType() { return Line.class; }

    @Override
    public Stream<Line> read(Path path) throws IOException {
        return range(path, 0, Files.size(path));
    }

    @Override
    public List<Stream<Line>> readSplits(Path path, int parts) throws IOException {
        List<Stream<Line>> splits = new ArrayList<>();
        try (FileChannel ch = FileChannel.open(path)) {
            long size = ch.size(), start = 0;
            for (int i = 1; i <= parts; i++) {
                long end = i == parts ? size
                        : LinesReader.nextLineStart(ch, Math.max(start, size / parts * i));
                splits.add(range(path, start, end));
                start = end;
            }
        }
        return splits;
    }

    private static Stream<Line> range(Path path, long start, long end) throws IOException {
        FileChannel ch = FileChannel.open(path);
        var lines = new Spliterators.AbstractSpliterator<Line>(Long.MAX_VALUE, Spliterator.ORDERED) {
            final byte[] buf = new byte[1 << 20];
            final Line line = new Line(buf);
            long filePos = start;
            int pos, limit;

            @Override
            public boolean tryAdvance(Consumer<? super Line> action) {
                int i = pos;
                while (true) {
                    while (i < limit && buf[i] != '\n') i++;
                    if (i < limit) break;

                    int kept = limit - pos;          // unfinished line: move it to the front
                    if (kept == buf.length) throw new IllegalStateException("Line too long");
                    System.arraycopy(buf, pos, buf, 0, kept);
                    pos = 0;
                    limit = i = kept;
                    if (!fill()) {
                        if (kept == 0) return false;
                        break;                       // last line without '\n'
                    }
                }
                line.start = pos;
                line.end = i;
                pos = Math.min(i + 1, limit);
                action.accept(line);
                return true;
            }

            private boolean fill() {
                int want = (int) Math.min(buf.length - limit, end - filePos);
                if (want <= 0) return false;
                try {
                    int n = ch.read(ByteBuffer.wrap(buf, limit, want), filePos);
                    if (n <= 0) return false;
                    filePos += n;
                    limit += n;
                    return true;
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            }
        };
        return StreamSupport.stream(lines, false).onClose(() -> {
            try { ch.close(); }
            catch (IOException e) { throw new UncheckedIOException(e); }
        });
    }

    static long nextLineStart(FileChannel ch, long pos) throws IOException {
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
}