package com.yizhang.rag.eval;

import java.util.List;

public record GoldenCase(
        String question,
        List<String> expectedSources,
        List<String> expectedKeywords
) {}
