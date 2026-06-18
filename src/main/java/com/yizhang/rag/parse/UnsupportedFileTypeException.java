package com.yizhang.rag.parse;

public class UnsupportedFileTypeException extends RuntimeException {

    public UnsupportedFileTypeException(String extension) {
        super("Unsupported file extension: " + extension);
    }
}
