package com.yizhang.rag.cli;

import com.yizhang.rag.eval.EvalRunner;
import com.yizhang.rag.generate.AnswerGenerator;
import com.yizhang.rag.generate.AnswerResponse;
import com.yizhang.rag.generate.Citation;
import com.yizhang.rag.ingest.IngestService;
import com.yizhang.rag.retrieve.Retriever;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.context.ConfigurableApplicationContext;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CliRunnerTest {

    private final IngestService ingestService = mock(IngestService.class);
    private final Retriever retriever = mock(Retriever.class);
    private final AnswerGenerator generator = mock(AnswerGenerator.class);
    private final EvalRunner evalRunner = mock(EvalRunner.class);
    private final ConfigurableApplicationContext ctx = mock(ConfigurableApplicationContext.class);

    private final CliRunner runner = new CliRunner(ingestService, retriever, generator, evalRunner, ctx);

    @Test
    void noFlagsReturnsNone() {
        assertThat(runner.execute()).isEqualTo(CliRunner.Outcome.NONE);
        verifyNoInteractions(ingestService, retriever, generator);
    }

    @Test
    void ingestFlagInvokesIngestService() throws IOException {
        when(ingestService.ingest(any(Path.class)))
                .thenReturn(new IngestService.IngestResult("sample.txt", 12, 100L));

        CliRunner.Outcome out = runner.execute("--ingest", "data/sample.txt");

        assertThat(out).isEqualTo(CliRunner.Outcome.SUCCESS);
        verify(ingestService).ingest(Path.of("data/sample.txt"));
    }

    @Test
    void queryFlagInvokesRetrieverAndGenerator() {
        Document hit = Document.builder().id("d:0").text("body")
                .metadata(java.util.Map.of("source", "d.txt", "index", 0)).build();
        when(retriever.retrieve(anyString())).thenReturn(List.of(hit));
        when(generator.answer(anyString(), anyList()))
                .thenReturn(new AnswerResponse("the answer", List.of(new Citation(1, "d.txt", 0, 0.9))));

        CliRunner.Outcome out = runner.execute("--query", "What?");

        assertThat(out).isEqualTo(CliRunner.Outcome.SUCCESS);
        verify(retriever).retrieve("What?");
        verify(generator).answer("What?", List.of(hit));
    }

    @Test
    void missingValueReturnsFailure() {
        assertThat(runner.execute("--ingest")).isEqualTo(CliRunner.Outcome.FAILURE);
        verifyNoInteractions(ingestService);
    }
}
