package com.yizhang.rag.chunk;

import com.yizhang.rag.config.RagProperties;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class TextChunker {

    private static final List<String> SEPARATORS = List.of("\n\n", "\n", ". ", " ");

    private final int size;
    private final int overlap;

    public TextChunker(RagProperties props) {
        this.size = props.chunk().size();
        this.overlap = props.chunk().overlap();
        if (overlap >= size) {
            throw new IllegalArgumentException("chunk.overlap must be smaller than chunk.size");
        }
    }

    public List<Chunk> chunk(String text, String source) {
        String trimmed = text.strip();
        if (trimmed.isEmpty()) {
            return List.of();
        }

        List<Chunk> chunks = new ArrayList<>();
        int n = trimmed.length();
        int start = 0;
        int idx = 0;

        while (start < n) {
            int end = Math.min(start + size, n);
            if (end < n) {
                end = findBreak(trimmed, start, end);
            }
            String piece = trimmed.substring(start, end).strip();
            if (!piece.isEmpty()) {
                chunks.add(new Chunk(piece, idx++, source));
            }
            if (end >= n) {
                break;
            }
            start = Math.max(end - overlap, start + 1);
        }
        return chunks;
    }

    private static int findBreak(String text, int start, int end) {
        int windowStart = start + (end - start) / 2;
        for (String sep : SEPARATORS) {
            int pos = text.lastIndexOf(sep, end - 1);
            if (pos >= windowStart) {
                return pos + sep.length();
            }
        }
        return end;
    }
}
