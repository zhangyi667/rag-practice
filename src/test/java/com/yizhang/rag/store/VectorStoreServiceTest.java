package com.yizhang.rag.store;

import com.yizhang.rag.chunk.Chunk;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class VectorStoreServiceTest {

    @Test
    void addConvertsChunksToDocumentsAndDelegates() {
        VectorStore store = mock(VectorStore.class);
        VectorStoreService svc = new VectorStoreService(store);

        svc.add(List.of(
                new Chunk("hello", 0, "doc.txt"),
                new Chunk("world", 1, "doc.txt")
        ));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Document>> captor = ArgumentCaptor.forClass(List.class);
        verify(store).add(captor.capture());

        List<Document> docs = captor.getValue();
        assertThat(docs).hasSize(2);
        assertThat(docs.get(0).getId()).isEqualTo("doc.txt:0");
        assertThat(docs.get(0).getText()).isEqualTo("hello");
        assertThat(docs.get(0).getMetadata()).containsEntry("source", "doc.txt");
        assertThat(docs.get(0).getMetadata()).containsEntry("index", 0);
    }

    @Test
    void addEmptyListSkipsStore() {
        VectorStore store = mock(VectorStore.class);
        new VectorStoreService(store).add(List.of());
        verifyNoInteractions(store);
    }

    @Test
    void searchBuildsSearchRequestAndReturnsHits() {
        VectorStore store = mock(VectorStore.class);
        Document hit = new Document("body", Map.of("source", "doc.txt"));
        when(store.similaritySearch(any(SearchRequest.class))).thenReturn(List.of(hit));

        List<Document> out = new VectorStoreService(store).search("question?", 3);

        assertThat(out).containsExactly(hit);

        ArgumentCaptor<SearchRequest> captor = ArgumentCaptor.forClass(SearchRequest.class);
        verify(store).similaritySearch(captor.capture());
        SearchRequest req = captor.getValue();
        assertThat(req.getQuery()).isEqualTo("question?");
        assertThat(req.getTopK()).isEqualTo(3);
    }
}
