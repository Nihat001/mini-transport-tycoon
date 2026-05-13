package com.transporttycoon.model.save;

import java.io.Serializable;

import com.transporttycoon.model.route.StopType;

/**
 * Serializable stop definition used by map and route save data.
 *
 * @param id unique stop identifier
 * @param name display name
 * @param positionX stop x position on the map
 * @param positionY stop y position on the map
 * @param type stop role used for loading and delivery behavior
 */
public record StopState(
        String id,
        String name,
        double positionX,
        double positionY,
        StopType type
) implements Serializable {
    private static final long serialVersionUID = 1L;
}
