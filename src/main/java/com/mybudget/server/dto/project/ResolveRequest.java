package com.mybudget.server.dto.project;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Resolving an objection, with an optional answer to the worker
@Getter
@Setter
@NoArgsConstructor
public class ResolveRequest {
    private String text;
}