package com.mybudget.server.modules;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.DBRef;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

// one file import; its rows carry importId = id, so it can be undone at once
@Getter @Setter
@NoArgsConstructor
@Document(collection = "imports")
public class ImportBatch {
    @Id
    private String id;
    @DBRef
    private User user;
    private String fileName;
    private LocalDateTime createdAt;
    private int incomes;
    private int expenses;
    // set when the user undid it (its rows are deleted)
    private LocalDateTime undoneAt;
}
