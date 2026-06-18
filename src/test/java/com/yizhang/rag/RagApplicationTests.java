package com.yizhang.rag;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@TestPropertySource(properties = {
        "spring.ai.openai.api-key=test",
        "spring.ai.anthropic.api-key=test",
        // Skip Chroma autoconfig — context-load test should not need a running Chroma.
        "spring.autoconfigure.exclude=org.springframework.ai.vectorstore.chroma.autoconfigure.ChromaVectorStoreAutoConfiguration"
})
@org.springframework.context.annotation.Import(RagApplicationTests.MockVectorStoreConfig.class)
class RagApplicationTests {

    @Test
    void contextLoads() {
    }

    @TestConfiguration
    static class MockVectorStoreConfig {
        @Bean
        @Primary
        public VectorStore vectorStore() {
            return Mockito.mock(VectorStore.class);
        }
    }
}
