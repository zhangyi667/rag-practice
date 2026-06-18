package com.yizhang.rag.store;

import com.yizhang.rag.chunk.Chunk;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class VectorStoreService {

    private static final Logger log = LoggerFactory.getLogger(VectorStoreService.class);

    private final VectorStore store;

    public VectorStoreService(VectorStore store) {
        this.store = store;
    }

    public void add(List<Chunk> chunks) {
        if (chunks.isEmpty()) {
            return;
        }
        List<Document> docs = chunks.stream().map(VectorStoreService::toDocument).toList();
        store.add(docs);
        log.debug("Added {} chunks to vector store", docs.size());
    }

    public List<Document> search(String query, int k) {
        SearchRequest req = SearchRequest.builder()
                .query(query)
                .topK(k)
                .build();
        return store.similaritySearch(req);
    }

    private static Document toDocument(Chunk c) {
        Map<String, Object> meta = new HashMap<>();
        meta.put("source", c.source());
        meta.put("index", c.index());
        return new Document(c.id(), c.text(), meta);
    }
}
