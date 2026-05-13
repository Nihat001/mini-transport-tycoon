package com.transporttycoon.model.save;

import java.io.Serializable;

import com.transporttycoon.model.goods.GoodsType;
import com.transporttycoon.model.vehicle.VehicleStatus;
import com.transporttycoon.model.vehicle.VehicleType;

/**
 * Serializable vehicle state captured inside a garage save record.
 *
 * <p>The state includes movement progress and route assignment so a loaded game
 * can resume vehicles near their previous operating state.</p>
 *
 * @param id unique vehicle identifier
 * @param type vehicle type used to reconstruct the concrete vehicle
 * @param positionX current map x position
 * @param positionY current map y position
 * @param status current vehicle status
 * @param currentLoad current cargo or passenger amount
 * @param cargoType type of carried cargo, or {@code null} when empty
 * @param assignedRouteId identifier of the assigned route, or {@code null}
 * @param vehicleStopIndex index of the route stop currently targeted
 * @param dwellTimeRemaining seconds remaining before departure from a stop
 * @param routeDirection route travel direction
 * @param homeGarageX home garage x tile
 * @param homeGarageY home garage y tile
 * @param returningToGarage whether the vehicle is currently returning home
 * @param purchaseYear in-game year when the vehicle was bought
 */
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
