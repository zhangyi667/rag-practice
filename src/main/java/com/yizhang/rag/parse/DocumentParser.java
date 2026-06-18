package com.yizhang.rag.parse;

import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

@Service
public class DocumentParser {

    private static final Set<String> SUPPORTED = Set.of("txt", "md");

    public String parse(Path path) throws IOException {
        String ext = extension(path);
        if (!SUPPORTED.contains(ext)) {
            throw new UnsupportedFileTypeException(ext);
        }
        return Files.readString(path, StandardCharsets.UTF_8);
    }

    private static String extension(Path path) {
        String name = path.getFileName().toString();
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toLowerCase();
    }
}
