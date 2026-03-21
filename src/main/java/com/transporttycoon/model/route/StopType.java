package com.transporttycoon.model.route;

/**
 * Type of stop indicating its function.
 */
public enum StopType {
    SUPPLY("Supply"),
    DEMAND("Demand"),
    NEUTRAL("Neutral");

    private final String displayName;

    StopType(String displayName) {
        this.displayName = displayName;
    }

    /**
     * Get display name of this stop type.
     *
     * @return the display name
     */
    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
