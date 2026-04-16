package com.transporttycoon.engine;

import com.transporttycoon.model.facility.City;

import java.util.List;
import java.util.function.DoubleConsumer;
import java.util.function.Supplier;

/**
 * Applies periodic demand regeneration for all cities.
 *
 * <p>This updater intentionally runs demand changes in larger time steps to keep
 * demand progression slow and stable across frame-rate differences.</p>
 */
public class DemandUpdater implements DoubleConsumer {
    private static final double DEFAULT_DEMAND_UPDATE_PERIOD_SECONDS = 2.0;

    private final Supplier<List<City>> citySupplier;
    private final double demandUpdatePeriodSeconds;
    private double elapsedSeconds;

    /**
     * Creates a demand updater with default update period.
     *
     * @param citySupplier supplies city instances to update
     */
    public DemandUpdater(Supplier<List<City>> citySupplier) {
        this(citySupplier, DEFAULT_DEMAND_UPDATE_PERIOD_SECONDS);
    }

    /**
     * Creates a demand updater with custom update period.
     *
     * @param citySupplier supplies city instances to update
     * @param demandUpdatePeriodSeconds update period in simulation seconds
     */
    public DemandUpdater(Supplier<List<City>> citySupplier, double demandUpdatePeriodSeconds) {
        if (citySupplier == null) {
            throw new IllegalArgumentException("City supplier cannot be null");
        }
        if (demandUpdatePeriodSeconds <= 0.0) {
            throw new IllegalArgumentException("Demand update period must be positive");
        }

        this.citySupplier = citySupplier;
        this.demandUpdatePeriodSeconds = demandUpdatePeriodSeconds;
        this.elapsedSeconds = 0.0;
    }

    /**
     * Applies one simulation tick worth of demand update progress.
     *
     * @param deltaSeconds elapsed simulation time in seconds
     */
    @Override
    public void accept(double deltaSeconds) {
        if (deltaSeconds <= 0.0) {
            return;
        }

        List<City> cities = citySupplier.get();
        if (cities == null || cities.isEmpty()) {
            return;
        }

        elapsedSeconds += deltaSeconds;
        int completePeriods = (int) Math.floor(elapsedSeconds / demandUpdatePeriodSeconds);
        if (completePeriods <= 0) {
            return;
        }

        elapsedSeconds -= completePeriods * demandUpdatePeriodSeconds;
        double demandDeltaSeconds = completePeriods * demandUpdatePeriodSeconds;

        for (City city : cities) {
            if (city == null) {
                continue;
            }
            city.applyDemandTick(demandDeltaSeconds);
        }
    }
}
