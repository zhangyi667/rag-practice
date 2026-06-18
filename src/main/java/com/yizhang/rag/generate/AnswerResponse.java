package com.yizhang.rag.generate;

import java.util.List;

public record AnswerResponse(String answer, List<Citation> citations) {}
