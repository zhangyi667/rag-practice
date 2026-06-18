package com.yizhang.rag.parse;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DocumentParserTest {

    private final DocumentParser parser = new DocumentParser();

    @Test
    void readsTxt(@TempDir Path tmp) throws IOException {
        Path file = tmp.resolve("hello.txt");
        Files.writeString(file, "hello world");

        assertThat(parser.parse(file)).isEqualTo("hello world");
    }

    @Test
    void readsMarkdown(@TempDir Path tmp) throws IOException {
        Path file = tmp.resolve("notes.md");
        Files.writeString(file, "# title\n\nbody");

        assertThat(parser.parse(file)).isEqualTo("# title\n\nbody");
    }

    @Test
    void rejectsUnsupportedExtension(@TempDir Path tmp) throws IOException {
        Path file = tmp.resolve("report.pdf");
        Files.writeString(file, "binary");

        assertThatThrownBy(() -> parser.parse(file))
                .isInstanceOf(UnsupportedFileTypeException.class)
                .hasMessageContaining("pdf");
    }

    @Test
    void rejectsExtensionless(@TempDir Path tmp) throws IOException {
        Path file = tmp.resolve("README");
        Files.writeString(file, "x");

        assertThatThrownBy(() -> parser.parse(file))
                .isInstanceOf(UnsupportedFileTypeException.class);
    }
}
