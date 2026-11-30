package com.mybudget.server.exeptions;

import lombok.Getter;

// A user has as many of something (accounts, categories...) as Quotas allows.
@Getter
public class QuotaExceededException extends RuntimeException {
    private final String what;
    private final int max;

    public QuotaExceededException(String what, int max) {
        super("You can have at most " + max + " " + what);
        this.what = what;
        this.max = max;
    }
}