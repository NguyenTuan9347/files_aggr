package com._4uruna.file_agg.reader.models;

/** A view of one line. Reused for every row, so never store it. */
public final class Line {
    public final byte[] buf;
    public int start, end;

    public Line(byte[] buf) { this.buf = buf; }
}