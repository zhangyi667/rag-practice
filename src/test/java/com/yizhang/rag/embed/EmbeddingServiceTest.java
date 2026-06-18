package com.yizhang.rag.embed;

import org.junit.jupiter.api.Test;
import org.springframework.ai.embedding.EmbeddingModel;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EmbeddingServiceTest {

    @Test
    void emptyInputSkipsModelCall() {
        EmbeddingModel model = mock(EmbeddingModel.class);
        EmbeddingService svc = new EmbeddingService(model);

        assertThat(svc.embed(List.of())).isEmpty();
        verify(model, times(0)).embed(anyList());
    }

    @Test
    void singleBatchPassesThrough() {
        EmbeddingModel model = mock(EmbeddingModel.class);
        List<String> texts = List.of("a", "b", "c");
        when(model.embed(texts)).thenReturn(List.of(
                new float[]{1f}, new float[]{2f}, new float[]{3f}));

        List<float[]> out = new EmbeddingService(model).embed(texts);

        assertThat(out).hasSize(3);
        verify(model, times(1)).embed(anyList());
    }

    @Test
    void splitsInputIntoBatchesOf100() {
        EmbeddingModel model = mock(EmbeddingModel.class);
        when(model.embed(anyList())).thenAnswer(inv -> {
            List<String> in = inv.getArgument(0);
            return in.stream().map(s -> new float[]{1f}).toList();
        });

        List<String> texts = IntStream.range(0, 250)
                .mapToObj(i -> "t" + i)
                .toList();

        List<float[]> out = new EmbeddingService(model).embed(texts);

        assertThat(out).hasSize(250);
        verify(model, times(3)).embed(anyList()); // 100 + 100 + 50
    }
}
