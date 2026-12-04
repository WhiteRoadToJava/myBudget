package com.mybudget.server.modules.enums;

// What a notification is about. The app writes the text from the type and its params
// (in the user's language), so nothing here is shown as it is.
public enum NotificationType {
    // a schedule ran by itself; params: name, kind, amount, currency
    SCHEDULE_DONE,
    // a schedule could not run; params: name
    SCHEDULE_FAILED,
    // a schedule was skipped because the subscription has ended; params: name
    SCHEDULE_SKIPPED,
    // a schedule was stopped (its account or debt is gone); params: name
    SCHEDULE_STOPPED,
    // a debt-payment schedule paid the last of the debt; params: name
    DEBT_FINISHED,
    // a weekly, monthly or yearly schedule (or a debt payment) runs tomorrow; params: name, kind, amount, currency
    SCHEDULE_TOMORROW,
    // the subscription ends in a few days; params: days, endsAt
    SUBSCRIPTION_ENDING,
    // the subscription ended yesterday; params: endsAt
    SUBSCRIPTION_ENDED,
    // the password was changed (in the settings or by a reset link)
    PASSWORD_CHANGED,
    // too many wrong passwords: logging in is locked for a while; params: minutes
    ACCOUNT_LOCKED
}