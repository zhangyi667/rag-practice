package com.yizhang.rag.chunk;

import com.yizhang.rag.config.RagProperties;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TextChunkerTest {

    private static TextChunker chunker(int size, int overlap) {
        RagProperties props = new RagProperties(
                new RagProperties.Chunk(size, overlap),
                new RagProperties.Retrieval(4)
        );
        return new TextChunker(props);
    }

    @Test
    void emptyTextReturnsNoChunks() {
        assertThat(chunker(100, 10).chunk("   ", "x.txt")).isEmpty();
    }

    @Test
    void singleSmallChunk() {
        List<Chunk> out = chunker(100, 10).chunk("hello world", "x.txt");
        assertThat(out).hasSize(1);
        assertThat(out.get(0).text()).isEqualTo("hello world");
        assertThat(out.get(0).index()).isZero();
        assertThat(out.get(0).source()).isEqualTo("x.txt");
    }

    @Test
    void splitsLongTextWithSequentialIndices() {
        String text = "a".repeat(120) + " " + "b".repeat(120) + " " + "c".repeat(120);
        List<Chunk> out = chunker(100, 20).chunk(text, "x.txt");

        assertThat(out).hasSizeGreaterThan(1);
        for (int i = 0; i < out.size(); i++) {
            assertThat(out.get(i).index()).isEqualTo(i);
        }
    }

    @Test
    void prefersParagraphBreak() {
        String text = "para one content goes here.\n\npara two content goes here.";
        List<Chunk> out = chunker(40, 5).chunk(text, "x.txt");

        // First chunk should snap to \n\n boundary at end of paragraph one.
        assertThat(out.get(0).text()).isEqualTo("para one content goes here.");
    }

    @Test
    void idCombinesSourceAndIndex() {
        Chunk c = new Chunk("hi", 3, "doc.txt");
        assertThat(c.id()).isEqualTo("doc.txt:3");
    }

    @Test
    void rejectsOverlapGreaterThanSize() {
        assertThatThrownBy(() -> chunker(50, 50))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
