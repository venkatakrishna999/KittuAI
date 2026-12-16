package com.kittuai.kittuai_backend.exception;

public class AIProviderException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public AIProviderException(String message) {
        super(message);
    }

    public AIProviderException(String message, Throwable cause) {
        super(message, cause);
    }
}