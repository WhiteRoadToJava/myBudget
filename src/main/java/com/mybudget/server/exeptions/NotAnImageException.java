package com.mybudget.server.exeptions;

public class NotAnImageException extends RuntimeException {
    public NotAnImageException() {
        super("Only images can be uploaded");
    }
}