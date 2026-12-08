package com.mybudget.server.dto.importing;

import java.util.List;

public record ImportRequest(String fileName, List<ImportRow> rows) {
}
