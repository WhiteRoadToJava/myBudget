package com.mybudget.server.dto.user;

import lombok.Data;

@Data
public class PreferencesRequest {
    private String language;
    private String baseCurrency;
    private String firstDayOfWeek;
    private String defaultAccountId;
    // how amounts are shown: CODE (1 250 SEK) or SYMBOL (1 250 kr); null = CODE
    private String amountDisplay;
    // the projects feature: menu item and "Project" field in the forms; null = off
    private Boolean projectsEnabled;
    // the look of the app: LIGHT, DARK or AUTO (follows the device); "" clears it
    private String theme;
    // on/off: the emailed code for a sign-in from a new browser
    private Boolean newDeviceApproval;

}
