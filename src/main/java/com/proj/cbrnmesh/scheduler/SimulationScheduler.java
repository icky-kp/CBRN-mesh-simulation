package com.proj.cbrnmesh.scheduler;

import com.proj.cbrnmesh.service.SimulationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * This class provides the "game loop" for the simulation.
 * It runs at a fixed rate (e.g., 60 FPS).
 */
@Component
public class SimulationScheduler {

    private final SimulationService simulationService;

    @Autowired
    public SimulationScheduler(SimulationService simulationService) {
        this.simulationService = simulationService;
    }

    /**
     * This method is executed at a fixed rate.
     * fixedRate = 16ms is approximately 60 frames per second.
     */
    @Scheduled(fixedRate = 16)
    public void runSimulationStep() {
        // 1. Update the simulation state (move packets, etc.)
        simulationService.update();

        // 2. Broadcast the new state to all connected web clients
        simulationService.broadcastSimulationState();
    }
}
