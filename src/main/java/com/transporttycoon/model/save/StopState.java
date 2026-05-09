package com.transporttycoon.model.save;

import java.io.Serializable;

import com.transporttycoon.model.route.StopType;

public record StopState(
        String id,
        String name,
        double positionX,
        double positionY,
        StopType type
) implements Serializable {
    private static final long serialVersionUID = 1L;
}
