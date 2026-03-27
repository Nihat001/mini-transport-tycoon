package com.transporttycoon.engine;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SimulationSpeedControllerTest {

    @Test
    void shouldUse1xByDefault() {
        SimulationSpeedController controller = new SimulationSpeedController();

        assertEquals(1, controller.getSpeedMultiplier());
        assertEquals(0.5, controller.scaleDelta(0.5), 1e-9);
    }

    @Test
    void shouldScaleDeltaFor2xAnd4x() {
        SimulationSpeedController controller = new SimulationSpeedController();
        controller.setSpeedMultiplier(2);
        assertEquals(2, controller.getSpeedMultiplier());
        assertEquals(1.0, controller.scaleDelta(0.5), 1e-9);

        controller.setSpeedMultiplier(4);
        assertEquals(4, controller.getSpeedMultiplier());
        assertEquals(2.0, controller.scaleDelta(0.5), 1e-9);
    }

    @Test
    void shouldRejectUnsupportedMultiplierValues() {
        SimulationSpeedController controller = new SimulationSpeedController();

        assertThrows(IllegalArgumentException.class, () -> controller.setSpeedMultiplier(0));
        assertThrows(IllegalArgumentException.class, () -> controller.setSpeedMultiplier(3));
        assertThrows(IllegalArgumentException.class, () -> controller.setSpeedMultiplier(-1));
    }
}