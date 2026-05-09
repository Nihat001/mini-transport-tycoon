package com.transporttycoon.model.save;

import java.io.Serializable;
import java.util.List;

public record GarageState(
        String name,
        int x,
        int y,
        int capacity,
        List<VehicleState> vehicles
) implements Serializable {
    private static final long serialVersionUID = 1L;
}
