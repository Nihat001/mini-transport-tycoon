package com.transporttycoon.model.save;

import java.io.Serializable;

import com.transporttycoon.model.road.BridgeType;
import com.transporttycoon.model.tile.TileType;

public record TileState(
        TileType tileType,
        boolean waterRiver,
        BridgeType bridgeType,
        int bridgeSpanLength,
        boolean bridgeOriginalWaterRiver
) implements Serializable {
    private static final long serialVersionUID = 1L;
}
