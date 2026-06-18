package com.yizhang.rag.retrieve;

import com.yizhang.rag.config.RagProperties;
import com.yizhang.rag.store.VectorStoreService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class Retriever {

    private static final Logger log = LoggerFactory.getLogger(Retriever.class);

    private final VectorStoreService store;
    private final int defaultTopK;

    public Retriever(VectorStoreService store, RagProperties props) {
        this.store = store;
        this.defaultTopK = props.retrieval().topK();
    }

    public List<Document> retrieve(String query) {
        return retrieve(query, defaultTopK);
    }

    public List<Document> retrieve(String query, int k) {
        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException("query must not be blank");
        }
        if (k <= 0) {
            throw new IllegalArgumentException("k must be positive");
        }
        List<Document> hits = store.search(query, k);
        log.debug("Retrieved {} hits for query length={} k={}", hits.size(), query.length(), k);
        return hits;
    }
}
