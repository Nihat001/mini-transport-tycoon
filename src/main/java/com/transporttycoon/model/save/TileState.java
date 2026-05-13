package com.transporttycoon.model.save;

import java.io.Serializable;

import com.transporttycoon.model.road.BridgeType;
import com.transporttycoon.model.tile.TileType;

/**
 * Serializable terrain and bridge metadata for one map tile.
 *
 * @param tileType restored terrain type
 * @param waterRiver whether a water tile is part of a river rather than a lake
 * @param bridgeType bridge type when {@code tileType} is {@link TileType#BRIDGE}
 * @param bridgeSpanLength bridge span length in tiles
 * @param bridgeOriginalWaterRiver whether the bridge replaced a river water tile
 */
public record TileState(
        TileType tileType,
        boolean waterRiver,
        BridgeType bridgeType,
        int bridgeSpanLength,
        boolean bridgeOriginalWaterRiver
) implements Serializable {
    private static final long serialVersionUID = 1L;
}
