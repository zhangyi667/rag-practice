package com.yizhang.rag.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record QueryRequest(@NotBlank String question, @Positive Integer k) {}
