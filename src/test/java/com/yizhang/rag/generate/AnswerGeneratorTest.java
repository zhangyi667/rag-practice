package com.yizhang.rag.generate;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AnswerGeneratorTest {

    @Test
    void emptyHitsShortCircuits() {
        ChatClient chat = mock(ChatClient.class);
        AnswerGenerator gen = new AnswerGenerator(chat);

        AnswerResponse resp = gen.answer("anything?", List.of());

        assertThat(resp.answer()).contains("I don't know");
        assertThat(resp.citations()).isEmpty();
        verifyNoInteractions(chat);
    }

    @Test
    void buildsNumberedContextAndCitations() {
        ChatClient chat = mock(ChatClient.class);
        ChatClient.ChatClientRequestSpec req = mock(ChatClient.ChatClientRequestSpec.class);
        ChatClient.CallResponseSpec resp = mock(ChatClient.CallResponseSpec.class);
        when(chat.prompt()).thenReturn(req);
        when(req.system(anyString())).thenReturn(req);
        when(req.user(anyString())).thenReturn(req);
        when(req.call()).thenReturn(resp);
        when(resp.content()).thenReturn("Sky is blue [1].");

        List<Document> hits = List.of(
                Document.builder().id("a.txt:0").text("Sky is blue.")
                        .metadata(Map.of("source", "a.txt", "index", 0))
                        .score(0.92).build(),
                Document.builder().id("b.txt:3").text("Grass is green.")
                        .metadata(Map.of("source", "b.txt", "index", 3))
                        .score(0.55).build()
        );

        AnswerResponse out = new AnswerGenerator(chat).answer("color of sky?", hits);

        ArgumentCaptor<String> userPrompt = ArgumentCaptor.forClass(String.class);
        verify(req).user(userPrompt.capture());
        verify(req, times(1)).system(anyString());

        String prompt = userPrompt.getValue();
        assertThat(prompt).contains("[1] (a.txt) Sky is blue.");
        assertThat(prompt).contains("[2] (b.txt) Grass is green.");
        assertThat(prompt).endsWith("Question: color of sky?");

        assertThat(out.answer()).isEqualTo("Sky is blue [1].");
        assertThat(out.citations()).containsExactly(
                new Citation(1, "a.txt", 0, 0.92),
                new Citation(2, "b.txt", 3, 0.55)
        );
    }
}
