package com.mybudget.server.dto.importing;

// row: its place in the request (0 = first); code: what is wrong, the app translates it
public record ImportError(int row, String code) {
}
