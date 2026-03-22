package com.transporttycoon.engine;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.DoubleConsumer;

/**
 * Drives the game's simulation update loop.
 *
 * <p>The engine repeatedly calculates a time delta and notifies registered
 * listeners. Game systems can subscribe to these updates later when they are
 * implemented.</p>
 */
public class SimulationEngine {
    private static final long DEFAULT_TICK_MILLIS = 50L;

    private final long tickMillis;
    private final List<DoubleConsumer> updateListeners;

    private ScheduledExecutorService executorService;
    private boolean running;
    private long lastUpdateNanos;

    /**
     * Creates a simulation engine with the default tick rate.
     */
    public SimulationEngine() {
        this(DEFAULT_TICK_MILLIS);
    }

    /**
     * Creates a simulation engine with a custom tick rate.
     *
     * @param tickMillis update interval in milliseconds
     * @throws IllegalArgumentException if {@code tickMillis} is not positive
     */
    public SimulationEngine(long tickMillis) {
        if (tickMillis <= 0) {
            throw new IllegalArgumentException("Tick interval must be positive");
        }
        this.tickMillis = tickMillis;
        this.updateListeners = new CopyOnWriteArrayList<>();
        this.running = false;
        this.lastUpdateNanos = 0L;
    }

    /**
     * Starts the update loop if it is not already running.
     */
    public synchronized void start() {
        if (running) {
            return;
        }

        running = true;
        lastUpdateNanos = System.nanoTime();
        executorService = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "simulation-engine");
            thread.setDaemon(true);
            return thread;
        });
        executorService.scheduleAtFixedRate(this::tick, 0L, tickMillis, TimeUnit.MILLISECONDS);
    }

    /**
     * Stops the update loop if it is running.
     */
    public synchronized void stop() {
        running = false;
        if (executorService != null) {
            executorService.shutdownNow();
            executorService = null;
        }
        lastUpdateNanos = 0L;
    }

    /**
     * Returns whether the engine is currently running.
     *
     * @return {@code true} when the loop is active, otherwise {@code false}
     */
    public synchronized boolean isRunning() {
        return running;
    }

    /**
     * Registers a listener that will be notified on each simulation tick.
     *
     * @param listener the listener to add
     * @throws IllegalArgumentException if the listener is {@code null}
     */
    public void addUpdateListener(DoubleConsumer listener) {
        if (listener == null) {
            throw new IllegalArgumentException("Listener cannot be null");
        }
        updateListeners.add(listener);
    }

    /**
     * Removes a previously registered listener.
     *
     * @param listener the listener to remove
     */
    public void removeUpdateListener(DoubleConsumer listener) {
        updateListeners.remove(listener);
    }

    /**
     * Runs a single simulation step manually.
     *
     * <p>This is useful for tests or for driving the simulation without the
     * background scheduler.</p>
     */
    public void updateOnce() {
        double deltaSeconds;
        synchronized (this) {
            long now = System.nanoTime();
            if (lastUpdateNanos == 0L) {
                lastUpdateNanos = now;
                deltaSeconds = tickMillis / 1000.0;
            } else {
                deltaSeconds = (now - lastUpdateNanos) / 1_000_000_000.0;
                lastUpdateNanos = now;
            }
        }

        notifyListeners(deltaSeconds);
    }

    private void tick() {
        if (!isRunning()) {
            return;
        }

        updateOnce();
    }

    private void notifyListeners(double deltaSeconds) {
        for (DoubleConsumer listener : updateListeners) {
            listener.accept(deltaSeconds);
        }
    }
}