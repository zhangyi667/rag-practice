package com.yizhang.rag.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "rag")
public record RagProperties(Chunk chunk, Retrieval retrieval) {

    public record Chunk(int size, int overlap) {}

    public record Retrieval(int topK) {}
}
