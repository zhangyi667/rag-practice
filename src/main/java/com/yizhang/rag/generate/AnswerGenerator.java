package com.yizhang.rag.generate;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class AnswerGenerator {

    private static final Logger log = LoggerFactory.getLogger(AnswerGenerator.class);

    private static final String SYSTEM_PROMPT = """
            You answer questions using ONLY the provided context passages.
            Cite the passage number in square brackets like [1] or [2,3] after any claim you draw from context.
            If the answer is not contained in the context, reply exactly: "I don't know based on the provided context."
            Keep answers concise.
            """;

    private final ChatClient chat;

    public AnswerGenerator(ChatClient chat) {
        this.chat = chat;
    }

    public AnswerResponse answer(String question, List<Document> hits) {
        if (hits.isEmpty()) {
            return new AnswerResponse(
                    "I don't know based on the provided context.",
                    List.of());
        }

        String contextBlock = renderContext(hits);
        String userPrompt = contextBlock + "\n\nQuestion: " + question;

        log.debug("Calling chat model with {} context passages", hits.size());
        String answer = chat.prompt()
                .system(SYSTEM_PROMPT)
                .user(userPrompt)
                .call()
                .content();

        return new AnswerResponse(answer, buildCitations(hits));
    }

    private static String renderContext(List<Document> hits) {
        StringBuilder sb = new StringBuilder("Context:\n");
        for (int i = 0; i < hits.size(); i++) {
            Document d = hits.get(i);
            String source = (String) d.getMetadata().getOrDefault("source", "unknown");
            sb.append('[').append(i + 1).append("] (").append(source).append(") ")
                    .append(d.getText()).append("\n\n");
        }
        return sb.toString().trim();
    }

    private static List<Citation> buildCitations(List<Document> hits) {
        List<Citation> out = new ArrayList<>(hits.size());
        for (int i = 0; i < hits.size(); i++) {
            Document d = hits.get(i);
            String source = (String) d.getMetadata().getOrDefault("source", "unknown");
            Object idxRaw = d.getMetadata().get("index");
            int idx = idxRaw instanceof Number n ? n.intValue() : -1;
            out.add(new Citation(i + 1, source, idx, d.getScore()));
        }
        return out;
    }
}
