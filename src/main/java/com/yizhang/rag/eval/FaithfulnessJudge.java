package com.yizhang.rag.eval;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class FaithfulnessJudge {

    private static final Logger log = LoggerFactory.getLogger(FaithfulnessJudge.class);

    private static final String SYSTEM = """
            You are a strict grader. Given CONTEXT passages, a QUESTION, and an ANSWER,
            decide if every factual claim in ANSWER is directly supported by CONTEXT.
            Reply with a single character: 1 if fully supported, 0 if any claim is not supported
            or if the answer fabricates information beyond the context. No other text.
            """;

    private final ChatClient chat;

    public FaithfulnessJudge(ChatClient chat) {
        this.chat = chat;
    }

    public boolean isFaithful(String question, String answer, List<Document> context) {
        StringBuilder ctx = new StringBuilder("CONTEXT:\n");
        for (int i = 0; i < context.size(); i++) {
            ctx.append('[').append(i + 1).append("] ").append(context.get(i).getText()).append("\n\n");
        }
        ctx.append("QUESTION: ").append(question).append("\n");
        ctx.append("ANSWER: ").append(answer);

        String verdict = chat.prompt()
                .system(SYSTEM)
                .user(ctx.toString())
                .call()
                .content()
                .trim();

        log.debug("Judge verdict for [{}]: {}", question, verdict);
        return verdict.startsWith("1");
    }
}
