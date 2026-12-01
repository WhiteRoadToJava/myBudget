package com.mybudget.server.modules.project;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// A partner (investor) of a project, kept inside the project.
// share: percent of the profit; all partners of a project add up to 100.
// accountId: optional, the account the user made for this person.
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ProjectPartner {
    private String id;
    private String name;
    private String accountId;
    private Double share;
}