package com.transporttycoon.model.save;

import java.io.Serializable;
import java.util.List;

public record RouteState(
        String id,
        String name,
        boolean isCircular,
        List<StopState> stops
) implements Serializable {
    private static final long serialVersionUID = 1L;
}
