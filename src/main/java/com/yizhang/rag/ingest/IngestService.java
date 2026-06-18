package com.yizhang.rag.ingest;

import com.yizhang.rag.chunk.Chunk;
import com.yizhang.rag.chunk.TextChunker;
import com.yizhang.rag.parse.DocumentParser;
import com.yizhang.rag.store.VectorStoreService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

@Service
public class IngestService {

    private static final Logger log = LoggerFactory.getLogger(IngestService.class);

    private final DocumentParser parser;
    private final TextChunker chunker;
    private final VectorStoreService store;

    public IngestService(DocumentParser parser, TextChunker chunker, VectorStoreService store) {
        this.parser = parser;
        this.chunker = chunker;
        this.store = store;
    }

    public IngestResult ingest(Path path) throws IOException {
        long startNs = System.nanoTime();

        String text = parser.parse(path);
        String source = path.getFileName().toString();
        List<Chunk> chunks = chunker.chunk(text, source);
        List<Chunk> contextual = chunks.stream()
                .map(c -> new Chunk("[" + source + "] " + c.text(), c.index(), c.source()))
                .toList();
        store.add(contextual);

        long elapsedMs = (System.nanoTime() - startNs) / 1_000_000;
        log.info("Ingested {}: {} chunks in {} ms", source, chunks.size(), elapsedMs);
        return new IngestResult(source, chunks.size(), elapsedMs);
    }

    public record IngestResult(String source, int chunkCount, long elapsedMs) {}
}
