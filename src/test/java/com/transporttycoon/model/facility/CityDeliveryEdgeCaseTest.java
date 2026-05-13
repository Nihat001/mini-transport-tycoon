package com.transporttycoon.model.facility;

import com.transporttycoon.model.goods.GoodsType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Focused edge-case tests for city delivery demand mechanics.
 *
 * <p>Covers: no-demand delivery (zero demand returns zero accepted),
 * duplicate delivery prevention (demand fully depleted → subsequent
 * deliveries are rejected at the model level).</p>
 */
class CityDeliveryEdgeCaseTest {

    private City city;

    @BeforeEach
    void setUp() {
        city = new City(0, 0, 4, 4, "Edge City");
    }

    // =========================================================================
    // No-demand delivery
    // =========================================================================

    @Test
    void deliverGoodsWhenDemandIsZeroReturnsZero() {
        city.setDemandFor(GoodsType.FOOD, 0);
        assertEquals(0, city.getDemandFor(GoodsType.FOOD));

        int accepted = city.deliverGoods(GoodsType.FOOD, 20);

        assertEquals(0, accepted,
                "Delivering to a city with zero demand must return 0 accepted units");
    }

    @Test
    void deliverGoodsWhenDemandIsZeroDoesNotChangeDemand() {
        city.setDemandFor(GoodsType.STEEL, 0);

        city.deliverGoods(GoodsType.STEEL, 50);

        assertEquals(0, city.getDemandFor(GoodsType.STEEL),
                "Demand must remain 0 when no goods can be accepted");
    }

    @Test
    void largeDeliveryWithZeroDemandIsFullyRejected() {
        city.setDemandFor(GoodsType.PASSENGERS, 0);

        int accepted = city.deliverGoods(GoodsType.PASSENGERS, Integer.MAX_VALUE / 2);

        assertEquals(0, accepted);
        assertEquals(0, city.getDemandFor(GoodsType.PASSENGERS));
    }

    @Test
    void deliverConsumerGoodsWhenDemandIsZeroReturnsZero() {
        city.setDemandFor(GoodsType.CONSUMER_GOODS, 0);

        int accepted = city.deliverGoods(GoodsType.CONSUMER_GOODS, 100);

        assertEquals(0, accepted);
    }

    @Test
    void unsupportedGoodsTypeDeliveryThrowsException() {
        // COAL is an industrial good not supported as city demand
        assertThrows(IllegalArgumentException.class,
                () -> city.deliverGoods(GoodsType.COAL, 10),
                "Delivering an unsupported goods type to a city must throw");
    }

    // =========================================================================
    // Duplicate delivery prevention
    // =========================================================================

    @Test
    void secondDeliveryAfterDemandDepletedReturnsZero() {
        city.setDemandFor(GoodsType.FOOD, 10);

        int firstDelivery = city.deliverGoods(GoodsType.FOOD, 10);
        assertEquals(10, firstDelivery, "First delivery should accept all 10 units");
        assertEquals(0, city.getDemandFor(GoodsType.FOOD));

        int secondDelivery = city.deliverGoods(GoodsType.FOOD, 5);
        assertEquals(0, secondDelivery,
                "Second delivery after demand depleted must be fully rejected");
    }

    @Test
    void demandRemainsZeroAfterMultipleDeliveriesWithNoRegen() {
        city.setDemandFor(GoodsType.STEEL, 15);
        city.setDemandIncreaseRatePerSecond(GoodsType.STEEL, 0.0); // disable regen

        city.deliverGoods(GoodsType.STEEL, 15);
        assertEquals(0, city.getDemandFor(GoodsType.STEEL));

        for (int i = 0; i < 5; i++) {
            int accepted = city.deliverGoods(GoodsType.STEEL, 10);
            assertEquals(0, accepted,
                    "Repeated deliveries without demand regen must always return 0");
            assertEquals(0, city.getDemandFor(GoodsType.STEEL));
        }
    }

    @Test
    void partialDeliveryDeductsExactAmountAndBlocksRemainder() {
        city.setDemandFor(GoodsType.PASSENGERS, 8);

        // First delivery exhausts all demand
        int firstAccepted = city.deliverGoods(GoodsType.PASSENGERS, 100);
        assertEquals(8, firstAccepted,
                "Delivery larger than demand must only accept up to demand");
        assertEquals(0, city.getDemandFor(GoodsType.PASSENGERS));

        // Any follow-up is rejected
        int followUp = city.deliverGoods(GoodsType.PASSENGERS, 1);
        assertEquals(0, followUp,
                "Follow-up delivery after full demand depletion must return 0");
    }

    @Test
    void onlyDepletedTypeBlocksItsDeliveriesNotOtherTypes() {
        city.setDemandFor(GoodsType.FOOD, 5);
        city.setDemandFor(GoodsType.STEEL, 20);

        // Deplete FOOD
        city.deliverGoods(GoodsType.FOOD, 5);
        assertEquals(0, city.getDemandFor(GoodsType.FOOD));

        // FOOD is blocked
        assertEquals(0, city.deliverGoods(GoodsType.FOOD, 10),
                "Depleted FOOD demand must block further FOOD deliveries");

        // STEEL is still available
        int steelAccepted = city.deliverGoods(GoodsType.STEEL, 10);
        assertEquals(10, steelAccepted,
                "STEEL demand should be unaffected by FOOD demand depletion");
    }

    @Test
    void demandCanBeRestoredAndDeliveryAcceptedAgain() {
        city.setDemandFor(GoodsType.FOOD, 0);

        // Confirm zero-demand is rejected
        assertEquals(0, city.deliverGoods(GoodsType.FOOD, 5));

        // Simulate demand regeneration
        city.setDemandFor(GoodsType.FOOD, 10);

        // Now delivery is accepted
        int accepted = city.deliverGoods(GoodsType.FOOD, 5);
        assertEquals(5, accepted,
                "Restored demand must allow deliveries again");
        assertEquals(5, city.getDemandFor(GoodsType.FOOD));
    }
}
