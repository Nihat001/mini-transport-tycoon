package com.transporttycoon.model.save;

import java.io.Serializable;
import java.util.List;

/**
 * Serializable route definition.
 *
 * <p>Stops are embedded as stop snapshots for portability, while restore logic
 * links them back to the canonical saved stops by identifier.</p>
 *
 * @param id unique route identifier
 * @param name display name
 * @param isCircular whether vehicles loop from the final stop to the first
 * @param stops ordered stops on the route
 */
public record RouteState(
        String id,
        String name,
        boolean isCircular,
        List<StopState> stops
) implements Serializable {
    private static final long serialVersionUID = 1L;
}
