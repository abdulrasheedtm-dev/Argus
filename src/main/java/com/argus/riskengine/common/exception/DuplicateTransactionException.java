package com.argus.riskengine.common.exception;

public class DuplicateTransactionException extends IllegalArgumentException {
    public DuplicateTransactionException(String message) {
        super(message);
    }
}
