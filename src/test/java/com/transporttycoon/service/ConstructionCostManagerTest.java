package com.transporttycoon.service;

import com.transporttycoon.model.player.Player;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConstructionCostManagerTest {

    @Test
    void chargeRoadConstructionShouldDeductMoneyWhenAffordable() {
        ConstructionCostManager manager = new ConstructionCostManager(120.0, 900.0, 500.0);
        Player player = new Player(500.0);

        boolean success = manager.chargeRoadConstruction(player);

        assertTrue(success);
        assertEquals(380.0, player.getMoney(), 1e-9);
    }

    @Test
    void chargeGarageConstructionShouldFailWhenFundsAreInsufficient() {
        ConstructionCostManager manager = new ConstructionCostManager(120.0, 900.0, 500.0);
        Player player = new Player(450.0);

        boolean success = manager.chargeGarageConstruction(player);

        assertFalse(success);
        assertEquals(450.0, player.getMoney(), 1e-9);
    }

    @Test
    void chargeRoadConstructionShouldApplyTerrainModifier() {
        ConstructionCostManager manager = new ConstructionCostManager(120.0, 900.0, 500.0);
        Player player = new Player(500.0);

        boolean success = manager.chargeRoadConstruction(player, 1.5);

        assertTrue(success);
        assertEquals(320.0, player.getMoney(), 1e-9);
    }

    @Test
    void canAffordGarageShouldConsiderTerrainModifier() {
        ConstructionCostManager manager = new ConstructionCostManager(120.0, 900.0, 500.0);
        Player player = new Player(1000.0);

        assertFalse(manager.canAffordGarage(player, 1.5));
        assertTrue(manager.canAffordGarage(player, 1.0));
    }

    @Test
    void costsShouldBeConfigurableViaSetters() {
        ConstructionCostManager manager = new ConstructionCostManager();
        manager.setRoadConstructionCost(75.0);
        manager.setGarageConstructionCost(650.0);

        assertEquals(75.0, manager.getRoadConstructionCost(), 1e-9);
        assertEquals(650.0, manager.getGarageConstructionCost(), 1e-9);
    }

    @Test
    void shouldRejectNegativeConfiguration() {
        ConstructionCostManager manager = new ConstructionCostManager();

        assertThrows(IllegalArgumentException.class, () -> manager.setRoadConstructionCost(-1.0));
        assertThrows(IllegalArgumentException.class, () -> manager.setGarageConstructionCost(-1.0));
        assertThrows(IllegalArgumentException.class, () -> manager.setStopConstructionCost(-1.0));
        assertThrows(IllegalArgumentException.class, () -> manager.calculateRoadConstructionCost(0.0));
        assertThrows(IllegalArgumentException.class, () -> manager.calculateGarageConstructionCost(-1.0));
        assertThrows(IllegalArgumentException.class, () -> manager.calculateStopConstructionCost(-1.0));
    }
}