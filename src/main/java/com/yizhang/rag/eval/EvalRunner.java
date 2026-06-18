package com.yizhang.rag.eval;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yizhang.rag.generate.AnswerGenerator;
import com.yizhang.rag.generate.AnswerResponse;
import com.yizhang.rag.retrieve.Retriever;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Component
public class EvalRunner {

    private static final Logger log = LoggerFactory.getLogger(EvalRunner.class);
    private static final String DEFAULT_GOLDEN_RESOURCE = "eval/golden.json";

    private final Retriever retriever;
    private final AnswerGenerator generator;
    private final FaithfulnessJudge judge;
    private final ObjectMapper mapper = new ObjectMapper();

    public EvalRunner(Retriever retriever, AnswerGenerator generator, FaithfulnessJudge judge) {
        this.retriever = retriever;
        this.generator = generator;
        this.judge = judge;
    }

    public List<EvalResult> run(String pathOrNull) throws IOException {
        List<GoldenCase> cases = loadCases(pathOrNull);
        List<EvalResult> results = new ArrayList<>();
        for (GoldenCase c : cases) {
            results.add(evaluate(c));
        }
        printReport(results);
        return results;
    }

    EvalResult evaluate(GoldenCase c) {
        List<Document> hits = retriever.retrieve(c.question());
        AnswerResponse resp = generator.answer(c.question(), hits);

        boolean hit = isHit(hits, c.expectedSources());
        int matched = countKeywords(resp.answer(), c.expectedKeywords());
        int total = c.expectedKeywords() == null ? 0 : c.expectedKeywords().size();
        boolean faithful = judge.isFaithful(c.question(), resp.answer(), hits);

        return new EvalResult(c.question(), hit, matched, total, faithful, resp.answer());
    }

    private List<GoldenCase> loadCases(String pathOrNull) throws IOException {
        if (pathOrNull != null && !pathOrNull.isBlank()) {
            try (InputStream in = Files.newInputStream(Path.of(pathOrNull))) {
                return mapper.readValue(in, new TypeReference<>() {});
            }
        }
        try (InputStream in = getClass().getClassLoader().getResourceAsStream(DEFAULT_GOLDEN_RESOURCE)) {
            if (in == null) {
                throw new IOException("Missing golden set: " + DEFAULT_GOLDEN_RESOURCE);
            }
            return mapper.readValue(in, new TypeReference<>() {});
        }
    }

    private static boolean isHit(List<Document> hits, List<String> expectedSources) {
        if (expectedSources == null || expectedSources.isEmpty()) {
            return true;
        }
        for (Document d : hits) {
            Object src = d.getMetadata().get("source");
            if (src != null && expectedSources.contains(src.toString())) {
                return true;
            }
        }
        return false;
    }

    private static int countKeywords(String answer, List<String> keywords) {
        if (keywords == null || keywords.isEmpty()) {
            return 0;
        }
        String lower = answer.toLowerCase(Locale.ROOT);
        int matched = 0;
        for (String k : keywords) {
            if (lower.contains(k.toLowerCase(Locale.ROOT))) {
                matched++;
            }
        }
        return matched;
    }

    private static void printReport(List<EvalResult> results) {
        System.out.println();
        System.out.println("== RAG Eval ==");
        int hits = 0;
        int faithful = 0;
        double kwSum = 0;
        for (int i = 0; i < results.size(); i++) {
            EvalResult r = results.get(i);
            if (r.hit()) hits++;
            if (r.faithful()) faithful++;
            kwSum += r.keywordScore();
            System.out.printf("Q%d %s hit=%s faithful=%s keywords=%d/%d%n",
                    i + 1,
                    (r.hit() && r.faithful()) ? "PASS" : "FAIL",
                    r.hit() ? "1" : "0",
                    r.faithful() ? "1" : "0",
                    r.keywordsMatched(),
                    r.keywordsTotal());
        }
        int n = results.size();
        System.out.println("---");
        System.out.printf("Hit-rate: %d/%d (%.0f%%)%n", hits, n, 100.0 * hits / n);
        System.out.printf("Faithful: %d/%d (%.0f%%)%n", faithful, n, 100.0 * faithful / n);
        System.out.printf("Keyword:  %.0f%% avg%n", 100.0 * kwSum / n);
    }
}
