package com.transporttycoon.engine;

import com.transporttycoon.model.route.Route;
import com.transporttycoon.model.route.Stop;
import com.transporttycoon.model.vehicle.Vehicle;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

/**
 * Tracks route and vehicle economy totals without depending on JavaFX.
 */
public class RouteEconomyTracker {
    private final Map<RouteVehicleKey, MutableRouteEconomy> entries = new LinkedHashMap<>();

    public void recordDelivery(Route route, Vehicle vehicle, double income) {
        if (route == null || vehicle == null || income <= 0.0) {
            return;
        }

        MutableRouteEconomy economy = entryFor(route, vehicle);
        economy.deliveryCount++;
        economy.totalRevenue += income;
        economy.lastDeliveryIncome = income;
    }

    public void recordRunningCost(Route route, Vehicle vehicle, double cost) {
        if (route == null || vehicle == null || cost <= 0.0) {
            return;
        }

        MutableRouteEconomy economy = entryFor(route, vehicle);
        economy.totalRunningCost += cost;
        economy.lastRunningCost = cost;
    }

    public List<RouteEconomySnapshot> getSnapshots() {
        List<RouteEconomySnapshot> snapshots = new ArrayList<>();
        for (MutableRouteEconomy economy : entries.values()) {
            double netProfit = economy.totalRevenue - economy.totalRunningCost;
            snapshots.add(new RouteEconomySnapshot(
                    economy.routeId,
                    economy.routeName,
                    economy.vehicleId,
                    economy.stopSummary,
                    economy.deliveryCount,
                    economy.totalRevenue,
                    economy.totalRunningCost,
                    netProfit,
                    economy.lastDeliveryIncome,
                    economy.lastRunningCost,
                    statusFor(economy.deliveryCount, netProfit)));
        }
        return List.copyOf(snapshots);
    }

    public void clear() {
        entries.clear();
    }

    private MutableRouteEconomy entryFor(Route route, Vehicle vehicle) {
        RouteVehicleKey key = new RouteVehicleKey(safeId(route), safeId(vehicle));
        return entries.computeIfAbsent(key, ignored -> new MutableRouteEconomy(route, vehicle));
    }

    private String statusFor(int deliveryCount, double netProfit) {
        if (deliveryCount == 0) {
            return "No deliveries yet";
        }
        return netProfit >= 0.0 ? "Profitable" : "Losing";
    }

    private String stopSummary(Route route) {
        if (route == null || route.getStops().isEmpty()) {
            return "No stops";
        }

        StringJoiner joiner = new StringJoiner(" -> ");
        for (Stop stop : route.getStops()) {
            String stopName = stop.getName();
            joiner.add(stopName == null || stopName.isBlank() ? stop.getId() : stopName);
        }
        return joiner.toString();
    }

    private String routeName(Route route) {
        if (route.getName() != null && !route.getName().isBlank()) {
            return route.getName();
        }
        String id = route.getId();
        return id == null || id.isBlank() ? "Unnamed route" : "Route " + id;
    }

    private String safeId(Route route) {
        String id = route.getId();
        return id == null || id.isBlank() ? "route@" + System.identityHashCode(route) : id;
    }

    private String safeId(Vehicle vehicle) {
        String id = vehicle.getId();
        return id == null || id.isBlank() ? "vehicle@" + System.identityHashCode(vehicle) : id;
    }

    private record RouteVehicleKey(String routeId, String vehicleId) {
    }

    public record RouteEconomySnapshot(
            String routeId,
            String routeName,
            String vehicleId,
            String stopSummary,
            int deliveries,
            double revenue,
            double runningCost,
            double netProfit,
            double lastDeliveryIncome,
            double lastRunningCost,
            String status
    ) {
    }

    private class MutableRouteEconomy {
        private final String routeId;
        private final String routeName;
        private final String vehicleId;
        private final String stopSummary;
        private int deliveryCount;
        private double totalRevenue;
        private double totalRunningCost;
        private double lastDeliveryIncome;
        private double lastRunningCost;

        private MutableRouteEconomy(Route route, Vehicle vehicle) {
            this.routeId = safeId(route);
            this.routeName = routeName(route);
            this.vehicleId = safeId(vehicle);
            this.stopSummary = stopSummary(route);
        }
    }
}
