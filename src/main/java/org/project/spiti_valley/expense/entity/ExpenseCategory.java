package org.project.spiti_valley.expense.entity;

public enum ExpenseCategory {
    TRANSPORT_TRAVELLING("Transport / Travelling"), FOOD("Food"),
    STAY_ACCOMMODATION("Stay / Accommodation"), ACTIVITIES("Activities"),
    SHOPPING("Shopping"), OTHERS_MISCELLANEOUS("Others / Miscellaneous");

    private final String displayName;
    ExpenseCategory(String displayName) { this.displayName = displayName; }
    public String getDisplayName() { return displayName; }
}
