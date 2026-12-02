package com.mybudget.server.modules.project;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// A client of one project (each project has its own list; the same person may be in several)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ProjectClient {
    private String id;
    private String name;
    private String phone;
    private String notes;
}