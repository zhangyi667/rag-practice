package com.yizhang.rag.chunk;

public record Chunk(String text, int index, String source) {

    public String id() {
        return source + ":" + index;
    }
}
