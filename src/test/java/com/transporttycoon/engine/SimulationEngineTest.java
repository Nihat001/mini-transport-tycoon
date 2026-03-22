package com.transporttycoon.engine;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SimulationEngineTest {

    @Test
    void updateOnceShouldNotifyListeners() {
        SimulationEngine simulationEngine = new SimulationEngine(50);
        AtomicInteger callCount = new AtomicInteger();
        AtomicReference<Double> lastDelta = new AtomicReference<>(0.0);

        simulationEngine.addUpdateListener(deltaSeconds -> {
            callCount.incrementAndGet();
            lastDelta.set(deltaSeconds);
        });

        simulationEngine.updateOnce();

        assertEquals(1, callCount.get());
        assertTrue(lastDelta.get() > 0.0);
    }

    @Test
    void startAndStopShouldToggleRunningState() {
        SimulationEngine simulationEngine = new SimulationEngine(50);

        simulationEngine.start();
        assertTrue(simulationEngine.isRunning());

        simulationEngine.stop();
        assertEquals(false, simulationEngine.isRunning());
    }
}