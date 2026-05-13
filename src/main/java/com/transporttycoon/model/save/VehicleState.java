package com.transporttycoon.model.save;

import java.io.Serializable;

import com.transporttycoon.model.goods.GoodsType;
import com.transporttycoon.model.vehicle.VehicleStatus;
import com.transporttycoon.model.vehicle.VehicleType;

public record VehicleState(
        String id,
        VehicleType type,
        double positionX,
        double positionY,
        VehicleStatus status,
        int currentLoad,
        GoodsType cargoType,
        String assignedRouteId,
        int vehicleStopIndex,
        double dwellTimeRemaining,
        int routeDirection,
        double homeGarageX,
        double homeGarageY,
        boolean returningToGarage,
        int purchaseYear
) implements Serializable {
    private static final long serialVersionUID = 1L;
}
