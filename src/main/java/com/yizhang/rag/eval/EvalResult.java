package com.yizhang.rag.eval;

public record EvalResult(
        String question,
        boolean hit,
        int keywordsMatched,
        int keywordsTotal,
        boolean faithful,
        String answer
) {
    public double keywordScore() {
        return keywordsTotal == 0 ? 1.0 : (double) keywordsMatched / keywordsTotal;
    }
}
