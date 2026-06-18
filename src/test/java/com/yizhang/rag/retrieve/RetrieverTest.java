package com.yizhang.rag.retrieve;

import com.yizhang.rag.config.RagProperties;
import com.yizhang.rag.store.VectorStoreService;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RetrieverTest {

    private static Retriever newRetriever(VectorStoreService store, int topK) {
        RagProperties props = new RagProperties(
                new RagProperties.Chunk(500, 50),
                new RagProperties.Retrieval(topK)
        );
        return new Retriever(store, props);
    }

    @Test
    void retrieveDelegatesToStoreWithDefaultK() {
        VectorStoreService store = mock(VectorStoreService.class);
        Document d = new Document("hit");
        when(store.search("q", 4)).thenReturn(List.of(d));

        List<Document> out = newRetriever(store, 4).retrieve("q");

        assertThat(out).containsExactly(d);
        verify(store).search("q", 4);
    }

    @Test
    void retrieveAcceptsExplicitK() {
        VectorStoreService store = mock(VectorStoreService.class);
        when(store.search("q", 7)).thenReturn(List.of());

        newRetriever(store, 4).retrieve("q", 7);

        verify(store).search("q", 7);
    }

    @Test
    void blankQueryRejected() {
        VectorStoreService store = mock(VectorStoreService.class);
        Retriever r = newRetriever(store, 4);

        assertThatThrownBy(() -> r.retrieve(""))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> r.retrieve("   "))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void nonPositiveKRejected() {
        VectorStoreService store = mock(VectorStoreService.class);
        Retriever r = newRetriever(store, 4);

        assertThatThrownBy(() -> r.retrieve("q", 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> r.retrieve("q", -1))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
