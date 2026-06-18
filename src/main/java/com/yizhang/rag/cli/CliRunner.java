package com.yizhang.rag.cli;

import com.yizhang.rag.eval.EvalRunner;
import com.yizhang.rag.generate.AnswerGenerator;
import com.yizhang.rag.generate.AnswerResponse;
import com.yizhang.rag.generate.Citation;
import com.yizhang.rag.ingest.IngestService;
import com.yizhang.rag.retrieve.Retriever;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

@Component
public class CliRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(CliRunner.class);

    private final IngestService ingestService;
    private final Retriever retriever;
    private final AnswerGenerator generator;
    private final EvalRunner evalRunner;
    private final ConfigurableApplicationContext context;

    public CliRunner(IngestService ingestService,
                     Retriever retriever,
                     AnswerGenerator generator,
                     EvalRunner evalRunner,
                     ConfigurableApplicationContext context) {
        this.ingestService = ingestService;
        this.retriever = retriever;
        this.generator = generator;
        this.evalRunner = evalRunner;
        this.context = context;
    }

    enum Outcome { NONE, SUCCESS, FAILURE }

    @Override
    public void run(String... args) {
        Outcome outcome = execute(args);
        if (outcome == Outcome.SUCCESS) exit(0);
        else if (outcome == Outcome.FAILURE) exit(1);
        // NONE → server keeps running for REST
    }

    Outcome execute(String... args) {
        int ingestIdx = indexOf(args, "--ingest");
        int queryIdx = indexOf(args, "--query");
        int evalIdx = indexOf(args, "--eval");
        if (ingestIdx < 0 && queryIdx < 0 && evalIdx < 0) {
            return Outcome.NONE;
        }
        try {
            if (ingestIdx >= 0) {
                requireValue(args, ingestIdx, "--ingest");
                runIngest(args[ingestIdx + 1]);
            }
            if (queryIdx >= 0) {
                requireValue(args, queryIdx, "--query");
                runQuery(args[queryIdx + 1]);
            }
            if (evalIdx >= 0) {
                String pathArg = (evalIdx + 1 < args.length && !args[evalIdx + 1].startsWith("--"))
                        ? args[evalIdx + 1] : null;
                evalRunner.run(pathArg);
            }
            return Outcome.SUCCESS;
        } catch (Exception e) {
            log.error("CLI command failed", e);
            return Outcome.FAILURE;
        }
    }

    private void runIngest(String path) throws IOException {
        IngestService.IngestResult result = ingestService.ingest(Path.of(path));
        System.out.printf("Ingested %s: %d chunks in %d ms%n",
                result.source(), result.chunkCount(), result.elapsedMs());
    }

    private void runQuery(String question) {
        var hits = retriever.retrieve(question);
        AnswerResponse resp = generator.answer(question, hits);

        System.out.println();
        System.out.println("Answer:");
        System.out.println(resp.answer());
        System.out.println();
        if (!resp.citations().isEmpty()) {
            System.out.println("Sources:");
            for (Citation c : resp.citations()) {
                String score = c.score() == null ? "n/a" : String.format("%.3f", c.score());
                System.out.printf("  [%d] %s:%d (score=%s)%n",
                        c.marker(), c.source(), c.index(), score);
            }
        }
    }

    private static int indexOf(String[] args, String flag) {
        for (int i = 0; i < args.length; i++) {
            if (flag.equals(args[i])) return i;
        }
        return -1;
    }

    private static void requireValue(String[] args, int idx, String flag) {
        if (idx + 1 >= args.length) {
            throw new IllegalArgumentException(flag + " requires a value");
        }
    }

    private void exit(int code) {
        // SpringApplication.exit triggers @PreDestroy so vector store is persisted.
        int actual = SpringApplication.exit(context, () -> code);
        System.exit(actual);
    }
}
