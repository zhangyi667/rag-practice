package com.yizhang.rag.ingest;

import com.yizhang.rag.chunk.Chunk;
import com.yizhang.rag.chunk.TextChunker;
import com.yizhang.rag.config.RagProperties;
import com.yizhang.rag.parse.DocumentParser;
import com.yizhang.rag.store.VectorStoreService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class IngestServiceTest {

    private static TextChunker chunker(int size, int overlap) {
        RagProperties props = new RagProperties(
                new RagProperties.Chunk(size, overlap),
                new RagProperties.Retrieval(4)
        );
        return new TextChunker(props);
    }

    @Test
    void ingestParsesChunksAndStores(@TempDir Path tmp) throws IOException {
        Path file = tmp.resolve("doc.txt");
        Files.writeString(file, "hello world this is a small document.");

        DocumentParser parser = new DocumentParser();
        TextChunker chk = chunker(20, 5);
        VectorStoreService store = mock(VectorStoreService.class);

        IngestService svc = new IngestService(parser, chk, store);
        IngestService.IngestResult result = svc.ingest(file);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Chunk>> captor = ArgumentCaptor.forClass(List.class);
        verify(store).add(captor.capture());

        List<Chunk> stored = captor.getValue();
        assertThat(stored).isNotEmpty();
        assertThat(stored).allMatch(c -> c.source().equals("doc.txt"));
        assertThat(stored).allMatch(c -> c.text().startsWith("[doc.txt] "));
        assertThat(result.source()).isEqualTo("doc.txt");
        assertThat(result.chunkCount()).isEqualTo(stored.size());
    }

    @Test
    void emptyFileProducesNoChunks(@TempDir Path tmp) throws IOException {
        Path file = tmp.resolve("empty.txt");
        Files.writeString(file, "");

        VectorStoreService store = mock(VectorStoreService.class);
        IngestService svc = new IngestService(new DocumentParser(), chunker(500, 50), store);

        IngestService.IngestResult result = svc.ingest(file);
        assertThat(result.chunkCount()).isZero();
    }
}
