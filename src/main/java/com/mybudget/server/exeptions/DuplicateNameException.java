package com.mybudget.server.exeptions;

// Two partners, clients, items or workers of one project with the same name (400, code DUPLICATE_NAME).
public class DuplicateNameException extends IllegalArgumentException {
    private final String name;

    public DuplicateNameException(String name) {
        super("The name \"" + name + "\" is used twice");
        this.name = name;
    }

    public String getName() {
        return name;
    }
}
