package com.mybudget.server.util;

import com.mybudget.server.exeptions.QuotaExceededException;

// The most of each thing one user may have, archived and hidden ones included.
// Far above real use; a user who fills the database with a script stops here.
public final class Quotas {

    public static final int ACCOUNTS = 50;
    public static final int CATEGORIES = 100;
    public static final int SCHEDULES = 100;
    public static final int DEBTS = 200;
    public static final int PROJECTS = 50;
    // sale lines in one project
    public static final int SALES = 5000;

    private Quotas() {
    }

    // `count` is how many the user has now, before the new one; throws when there is no room
    public static void checkRoom(String what, long count, int max) {
        if (count >= max) {
            throw new QuotaExceededException(what, max);
        }
    }
}