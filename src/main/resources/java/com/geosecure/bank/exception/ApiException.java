package com.geosecure.bank.exception;

public class ApiException extends RuntimeException {
    public ApiException(String message) {
        super(message);
    }
}
