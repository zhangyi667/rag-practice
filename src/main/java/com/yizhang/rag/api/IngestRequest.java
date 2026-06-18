package com.yizhang.rag.api;

import jakarta.validation.constraints.NotBlank;

public record IngestRequest(@NotBlank String path) {}
