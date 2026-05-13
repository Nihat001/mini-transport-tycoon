package com.transporttycoon.model.save;

import java.io.Serializable;
import java.util.List;

/**
 * Serializable snapshot of a garage and vehicles stored there.
 *
 * @param name display name
 * @param x garage tile x coordinate
 * @param y garage tile y coordinate
 * @param capacity maximum vehicle capacity
 * @param vehicles vehicles stored in this garage at save time
 */
public record GarageState(
        String name,
        int x,
        int y,
        int capacity,
        List<VehicleState> vehicles
) implements Serializable {
    private static final long serialVersionUID = 1L;
}
