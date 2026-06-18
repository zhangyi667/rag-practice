package com.yizhang.rag.eval;

import com.yizhang.rag.generate.AnswerGenerator;
import com.yizhang.rag.generate.AnswerResponse;
import com.yizhang.rag.retrieve.Retriever;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class EvalRunnerTest {

    private final Retriever retriever = mock(Retriever.class);
    private final AnswerGenerator generator = mock(AnswerGenerator.class);
    private final FaithfulnessJudge judge = mock(FaithfulnessJudge.class);
    private final EvalRunner runner = new EvalRunner(retriever, generator, judge);

    private static Document doc(String source, String text) {
        return Document.builder().id(source + ":0").text(text)
                .metadata(Map.of("source", source, "index", 0)).build();
    }

    @Test
    void evaluateCountsKeywordsAndHit() {
        Document hit = doc("sample.txt", "vectors and angles");
        when(retriever.retrieve(anyString())).thenReturn(List.of(hit));
        when(generator.answer(anyString(), anyList()))
                .thenReturn(new AnswerResponse("cosine measures angle between vectors", List.of()));
        when(judge.isFaithful(anyString(), anyString(), any())).thenReturn(true);

        GoldenCase c = new GoldenCase(
                "what is cosine?",
                List.of("sample.txt"),
                List.of("angle", "vectors", "missing"));
        EvalResult r = runner.evaluate(c);

        assertThat(r.hit()).isTrue();
        assertThat(r.keywordsMatched()).isEqualTo(2);
        assertThat(r.keywordsTotal()).isEqualTo(3);
        assertThat(r.faithful()).isTrue();
    }

    @Test
    void missingSourceIsNotHit() {
        when(retriever.retrieve(anyString()))
                .thenReturn(List.of(doc("other.txt", "noise")));
        when(generator.answer(anyString(), anyList()))
                .thenReturn(new AnswerResponse("answer", List.of()));
        when(judge.isFaithful(anyString(), anyString(), any())).thenReturn(false);

        EvalResult r = runner.evaluate(new GoldenCase("q?", List.of("sample.txt"), List.of()));

        assertThat(r.hit()).isFalse();
        assertThat(r.faithful()).isFalse();
        assertThat(r.keywordsTotal()).isZero();
        assertThat(r.keywordScore()).isEqualTo(1.0); // empty keywords → 100% by convention
    }

    @Test
    void loadsDefaultGoldenSetFromClasspath() throws Exception {
        when(retriever.retrieve(anyString())).thenReturn(List.of());
        when(generator.answer(anyString(), anyList()))
                .thenReturn(new AnswerResponse("dunno", List.of()));
        when(judge.isFaithful(anyString(), anyString(), any())).thenReturn(true);

        List<EvalResult> out = runner.run(null);

        assertThat(out).isNotEmpty(); // 3 cases in src/main/resources/eval/golden.json
    }
}
