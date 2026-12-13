package com.mybudget.server.exeptions;

import com.mybudget.server.dto.importing.ImportError;
import lombok.Getter;

import java.util.List;

// IMPORT_INVALID (400, with the rows' errors) or IMPORT_LIMIT (429): nothing was saved
@Getter
public class ImportRejectedException extends RuntimeException {
    private final String code;
    private final List<ImportError> errors;

    public ImportRejectedException(String code, List<ImportError> errors) {
        super(code);
        this.code = code;
        this.errors = errors;
    }
}
