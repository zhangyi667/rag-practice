package com.yizhang.rag.api;

import com.yizhang.rag.generate.AnswerGenerator;
import com.yizhang.rag.generate.AnswerResponse;
import com.yizhang.rag.generate.Citation;
import com.yizhang.rag.ingest.IngestService;
import com.yizhang.rag.parse.UnsupportedFileTypeException;
import com.yizhang.rag.retrieve.Retriever;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.springframework.mock.web.MockMultipartFile;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {RagController.class, ApiExceptionHandler.class})
class RagControllerTest {

    @Autowired
    MockMvc mvc;

    @MockBean
    IngestService ingestService;
    @MockBean
    Retriever retriever;
    @MockBean
    AnswerGenerator generator;

    @Test
    void ingestReturnsResult() throws Exception {
        when(ingestService.ingest(any(Path.class)))
                .thenReturn(new IngestService.IngestResult("doc.txt", 5, 42L));

        mvc.perform(post("/api/ingest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"path\":\"data/doc.txt\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("doc.txt"))
                .andExpect(jsonPath("$.chunkCount").value(5));
    }

    @Test
    void ingestBlankPathReturns400() throws Exception {
        mvc.perform(post("/api/ingest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"path\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void ingestUnsupportedExtensionReturns415() throws Exception {
        when(ingestService.ingest(any(Path.class)))
                .thenThrow(new UnsupportedFileTypeException("pdf"));

        mvc.perform(post("/api/ingest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"path\":\"x.pdf\"}"))
                .andExpect(status().isUnsupportedMediaType());
    }

    @Test
    void queryDefaultsKWhenAbsent() throws Exception {
        Document hit = Document.builder().id("d:0").text("body")
                .metadata(Map.of("source", "d.txt", "index", 0)).build();
        when(retriever.retrieve(anyString())).thenReturn(List.of(hit));
        when(generator.answer(anyString(), anyList()))
                .thenReturn(new AnswerResponse("ans", List.of(new Citation(1, "d.txt", 0, 0.9))));

        mvc.perform(post("/api/query")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"q?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("ans"))
                .andExpect(jsonPath("$.citations[0].source").value("d.txt"));

        verify(retriever).retrieve("q?");
    }

    @Test
    void queryPassesExplicitK() throws Exception {
        when(retriever.retrieve(anyString(), anyInt())).thenReturn(List.of());
        when(generator.answer(anyString(), anyList()))
                .thenReturn(new AnswerResponse("none", List.of()));

        mvc.perform(post("/api/query")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"q?\",\"k\":7}"))
                .andExpect(status().isOk());

        verify(retriever).retrieve("q?", 7);
    }

    @Test
    void queryBlankQuestionReturns400() throws Exception {
        mvc.perform(post("/api/query")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void queryIoFailureReturns500() throws Exception {
        when(retriever.retrieve(anyString())).thenThrow(new RuntimeException("boom"));

        mvc.perform(post("/api/query")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"q?\"}"))
                .andExpect(status().is5xxServerError());
    }

    @Test
    void ingestFileNotFoundReturns404() throws Exception {
        when(ingestService.ingest(any(Path.class)))
                .thenThrow(new java.nio.file.NoSuchFileException("missing.txt"));

        mvc.perform(post("/api/ingest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"path\":\"missing.txt\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void uploadIngestsSavedFile() throws Exception {
        when(ingestService.ingest(any(Path.class)))
                .thenReturn(new IngestService.IngestResult("test.txt", 3, 50L));

        MockMultipartFile file = new MockMultipartFile(
                "file", "test.txt", "text/plain", "hello world".getBytes());

        mvc.perform(multipart("/api/upload").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("test.txt"))
                .andExpect(jsonPath("$.chunkCount").value(3));
    }

    @Test
    void uploadEmptyFileReturns400() throws Exception {
        MockMultipartFile empty = new MockMultipartFile(
                "file", "x.txt", "text/plain", new byte[0]);

        mvc.perform(multipart("/api/upload").file(empty))
                .andExpect(status().isBadRequest());
    }

    @Test
    void uploadUnsupportedExtensionReturns415() throws Exception {
        when(ingestService.ingest(any(Path.class)))
                .thenThrow(new UnsupportedFileTypeException("pdf"));

        MockMultipartFile file = new MockMultipartFile(
                "file", "x.pdf", "application/pdf", "binary".getBytes());

        mvc.perform(multipart("/api/upload").file(file))
                .andExpect(status().isUnsupportedMediaType());
    }

    // Suppress checked exception in test signature
    @SuppressWarnings("unused")
    private static IOException ioCheck() {
        return new IOException();
    }
}
