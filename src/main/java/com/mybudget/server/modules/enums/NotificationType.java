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
    ACCOUNT_LOCKED,
    // a project client should pay tomorrow and still owes; params: name, project, amount ("1,200 USD + 300 SEK")
    CLIENT_PAYMENT_DUE,
    // a project client's due date was yesterday and he still owes; params: name, project, amount
    CLIENT_PAYMENT_LATE,
    // to the owner: a worker wrote to the project; params: name (the worker), project
    WORKER_MESSAGE,
    // to the owner: a worker objected to a day or a payment; params: name, project
    WORKER_OBJECTION,
    // to the worker: the owner answered; params: project
    PROJECT_REPLY,
    // to the worker: the owner resolved his objection; params: project
    OBJECTION_RESOLVED
}