package com.proj.cbrnmesh.controller;

import com.proj.cbrnmesh.service.SimulationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST Controller for receiving commands from the frontend.
 */
@RestController
@RequestMapping("/api/sim")
public class SimulationController {

    @Autowired
    private SimulationService simulationService;

    /**
     * Triggers a new CBRN event in the simulation.
     */
    @PostMapping("/trigger-event")
    public ResponseEntity<String> triggerEvent() {
        simulationService.triggerCbrnEvent();
        return ResponseEntity.ok("CBRN event triggered");
    }

    /**
     * Toggles a node's active state (on/off).
     * @param nodeId The ID of the node to toggle
     */
    @PostMapping("/toggle-node/{nodeId}")
    public ResponseEntity<String> toggleNode(@PathVariable String nodeId) {
        simulationService.toggleNodeActive(nodeId);
        return ResponseEntity.ok("Node " + nodeId + " toggled");
    }

    /**
     * Triggers a regeneration of the network topology.
     */
    @PostMapping("/regenerate-topology")
    public ResponseEntity<String> regenerateTopology() {
        simulationService.regenerateTopology();
        return ResponseEntity.ok("Topology regenerated");
    }
}
