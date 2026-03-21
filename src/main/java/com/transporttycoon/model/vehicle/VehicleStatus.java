package com.transporttycoon.model.vehicle;

/**
 * Possible states a vehicle can be in.
 */
public enum VehicleStatus {
    IDLE("Idle"),
    MOVING("Moving"),
    LOADING("Loading"),
    UNLOADING("Unloading"),
    MAINTENANCE("Maintenance"),
    BROKEN("Broken");

    private final String displayName;

    VehicleStatus(String displayName) {
        this.displayName = displayName;
    }

    /**
     * Get display name of this status.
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
