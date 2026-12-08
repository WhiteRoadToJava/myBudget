package com.mybudget.server.dto.importing;

import java.util.List;

// the rows (by place in the request) that the user already has
public record ImportCheckResponse(List<Integer> duplicates) {
}
