package com.yizhang.rag.api;

import com.yizhang.rag.generate.AnswerGenerator;
import com.yizhang.rag.generate.AnswerResponse;
import com.yizhang.rag.ingest.IngestService;
import com.yizhang.rag.retrieve.Retriever;
import jakarta.validation.Valid;
import org.springframework.ai.document.Document;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;

@RestController
@RequestMapping("/api")
public class RagController {

    private static final Path UPLOAD_DIR = Paths.get("uploads");

    private final IngestService ingestService;
    private final Retriever retriever;
    private final AnswerGenerator generator;

    public RagController(IngestService ingestService, Retriever retriever, AnswerGenerator generator) {
        this.ingestService = ingestService;
        this.retriever = retriever;
        this.generator = generator;
    }

    @PostMapping("/ingest")
    public IngestService.IngestResult ingest(@Valid @RequestBody IngestRequest req) throws IOException {
        return ingestService.ingest(Path.of(req.path()));
    }

    @PostMapping("/query")
    public AnswerResponse query(@Valid @RequestBody QueryRequest req) {
        List<Document> hits = req.k() == null
                ? retriever.retrieve(req.question())
                : retriever.retrieve(req.question(), req.k());
        return generator.answer(req.question(), hits);
    }

    @PostMapping(value = "/upload", consumes = "multipart/form-data")
    public IngestService.IngestResult upload(@RequestParam("file") MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("file must not be empty");
        }
        String original = file.getOriginalFilename();
        if (original == null || original.isBlank()) {
            throw new IllegalArgumentException("filename missing");
        }
        String safeName = Paths.get(original).getFileName().toString();

        Files.createDirectories(UPLOAD_DIR);
        Path target = UPLOAD_DIR.resolve(safeName);
        try (var in = file.getInputStream()) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        }
        return ingestService.ingest(target);
    }
}
