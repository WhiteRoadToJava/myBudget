package com.mybudget.server.modules;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class UserPreferences {
    private String language;
    private String baseCurrency;
    private String firstDayOfWeek;
    private String defaultAccountId;
    // how amounts are shown: CODE (1 250 SEK) or SYMBOL (1 250 kr); null = CODE
    private String amountDisplay;
    // the projects feature: menu item and "Project" field in the forms; null = off
    private Boolean projectsEnabled;
    // the look of the app: LIGHT, DARK or AUTO (follows the device); null = not chosen yet
    private String theme;
    // a sign-in from a new browser needs the emailed code; null = on (the default)
    private Boolean newDeviceApproval;
}
