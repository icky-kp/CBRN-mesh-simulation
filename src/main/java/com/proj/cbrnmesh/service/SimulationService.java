package com.proj.cbrnmesh.service;

import com.proj.cbrnmesh.core.NetworkNode;
import com.proj.cbrnmesh.dto.LogMessage;
import com.proj.cbrnmesh.dto.SimulationStateDTO;
import com.proj.cbrnmesh.model.CbrnData;
import com.proj.cbrnmesh.model.DataPacket;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

/**
 * The main engine for the simulation.
 * Holds the state of all nodes and packets, and runs the update loop.
 */


@Service
public class SimulationService {

    // Thread-safe collections to hold the simulation state
    private final Map<String, NetworkNode> nodes = new ConcurrentHashMap<>();
    private final List<DataPacket> packets = new CopyOnWriteArrayList<>();

    private final String serverNodeId = "0";
    // This is no longer final, as it will be randomly assigned
    private String sensorNodeId = "8";

    // Used to send messages to the WebSocket
    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    // --- New fields for Heartbeat generation ---
    private long lastHeartbeatTimestamp = 0;
    private static final long HEARTBEAT_INTERVAL_MS = 10000; // 10 seconds

    // --- New fields for topology generation ---
    private static final int CANVAS_WIDTH = 800;
    private static final int CANVAS_HEIGHT = 600;
    private static final int PADDING = 50; // Keep nodes away from edges
    private static final int NODE_COUNT = 12; // Total nodes including server
    private static final int NODE_RANGE = 150;

    /**
     * Initialize the simulation with a static set of nodes.
     * This is called once when the service is created.
     */
    @PostConstruct
    private void init() {
        generateRandomTopology();
    }

    /**
     * Creates a new, random topology of nodes.
     * This is the new replacement for the hardcoded 'init'.
     */
    private void generateRandomTopology() {
        logToFrontend("--- Generating New Random Topology ---", true);
        // Clear all existing state
        nodes.clear();
        packets.clear();

        // 1. Create Server (Node 0) at the center
        nodes.put("0", new NetworkNode("0", CANVAS_WIDTH / 2.0, CANVAS_HEIGHT / 2.0, NODE_RANGE, "SERVER", "#00FF00"));

        // 2. Create random nodes
        Random rand = new Random();
        List<String> nodeIds = new ArrayList<>(); // To pick a sensor from
        for (int i = 1; i < NODE_COUNT; i++) {
            String nodeId = Integer.toString(i);
            double x = rand.nextInt(CANVAS_WIDTH - 2 * PADDING) + PADDING;
            double y = rand.nextInt(CANVAS_HEIGHT - 2 * PADDING) + PADDING;

            // Assign a color based on which "ring" it would have been in
            String color = (i < 7) ? "#FFFFFF" : "#AAAAFF";

            nodes.put(nodeId, new NetworkNode(nodeId, x, y, NODE_RANGE, "NODE", color));
            nodeIds.add(nodeId);
        }

        // 3. Promote one random node to be the SENSOR
        int sensorIndex = rand.nextInt(nodeIds.size());
        this.sensorNodeId = nodeIds.get(sensorIndex);

        NetworkNode sensorNode = nodes.get(this.sensorNodeId);
        if (sensorNode != null) {
            sensorNode.setNodeType("SENSOR");
            sensorNode.setColor("#FFD700"); // Gold
            logToFrontend("Node " + sensorNodeId + " selected as SENSOR.", true);
        }

        // 4. Calculate neighbor connections for the new topology
        discoverNeighbors();
    }

    /**
     * Public method to trigger topology regeneration from the controller.
     */
    public void regenerateTopology() {
        generateRandomTopology();
    }

    /**
     * Main simulation update loop. Called by the scheduler ~60x/sec.
     */
    public void update() {
        generateHeartbeats(); // New method call
        movePackets();
        broadcastSimulationState(); // Correct method name
    }

    /**
     * Periodically generates heartbeat packets from all active nodes.
     */
    private void generateHeartbeats() {
        long now = System.currentTimeMillis();
        if (now - lastHeartbeatTimestamp < HEARTBEAT_INTERVAL_MS) {
            return; // Not time yet
        }
        lastHeartbeatTimestamp = now;
        logToFrontend("Generating network-wide heartbeats...");

        for (NetworkNode node : nodes.values()) {
            // Create a heartbeat if the node is active and is not the server
            if (node.isActive() && !node.getNodeType().equals("SERVER")) {
                // Check if this node already has a heartbeat in transit
                boolean heartbeatInFlight = packets.stream()
                        .anyMatch(p -> p.getSourceId().equals(node.getNodeId()) && p.getType() == DataPacket.PacketType.HEARTBEAT);

                if (!heartbeatInFlight) {
                    createHeartbeatPacket(node.getNodeId());
                }
            }
        }
    }

    /**
     * Creates and sends a new HEARTBEAT packet from a specific node.
     */
    private void createHeartbeatPacket(String sourceId) {
        NetworkNode source = nodes.get(sourceId);
        if (source == null || !source.isActive()) return; // Should not happen, but good check

        Queue<NetworkNode> path = findShortestPath(sourceId, serverNodeId);

        if (path == null || path.isEmpty()) {
            logToFrontend(String.format("Node %s (heartbeat) has no path to server.", sourceId), true);
            return;
        }

        path.poll(); // Discard self
        NetworkNode firstHop = path.poll();

        if (firstHop == null) {
            logToFrontend(String.format("Node %s (heartbeat) is isolated.", sourceId), true);
            return;
        }

        // Create the packet
        DataPacket packet = new DataPacket(
                UUID.randomUUID().toString().substring(0, 4), // Short random ID
                sourceId,
                serverNodeId,
                System.currentTimeMillis(),
                null, // No CBRN data for a heartbeat
                path, // The rest of the path
                DataPacket.PacketType.HEARTBEAT // Set the type
        );
        packet.setX(source.getX()); // Start at the source
        packet.setY(source.getY());
        packet.setCurrentTarget(firstHop); // Set the first target

        packets.add(packet);
    }


    /**
     * Recalculates neighbors for all nodes.
     * Only connects nodes that are active and within range.
     */
    private void discoverNeighbors() {
        for (NetworkNode nodeA : nodes.values()) {
            nodeA.clearNeighbors();
            // Inactive nodes can't have neighbors
            if (!nodeA.isActive()) {
                continue;
            }

            for (NetworkNode nodeB : nodes.values()) {
                // Connect if: not the same node, B is active, and within range
                if (!nodeA.equals(nodeB) && nodeB.isActive()) {
                    double dist = Math.hypot(nodeA.getX() - nodeB.getX(), nodeA.getY() - nodeB.getY());
                    if (dist < nodeA.getRange()) {
                        nodeA.addNeighbor(nodeB);
                    }
                }
            }
        }
    }

    /**
     * Moves all active packets towards their next hop.
     */
    private void movePackets() {
        for (DataPacket packet : packets) {
            NetworkNode nextHop = packet.getCurrentTarget();
            if (nextHop == null) {
                packets.remove(packet); // Packet has no target, remove it
                continue;
            }

            // Check if the target node has been deactivated mid-transit
            if (!nextHop.isActive()) {
                logToFrontend(String.format("Packet %s target %s became inactive. Finding new path from %s.",
                        packet.getPacketId(), nextHop.getNodeId(), packet.getSourceId()), true);
                // Reroute from the *original* source. A real-world protocol might try to reroute
                // from the packet's current location, but this is simpler to simulate.
                reroutePacket(packet);
                continue;
            }

            double dx = nextHop.getX() - packet.getX();
            double dy = nextHop.getY() - packet.getY();
            double dist = Math.hypot(dx, dy);
            double speed = 2.0; // Simulation speed of the packet

            if (dist < speed) {
                // Arrived at intermediate hop
                packet.setX(nextHop.getX());
                packet.setY(nextHop.getY());
                packet.incrementHopCount();

                if (nextHop.getNodeId().equals(packet.getDestinationId())) { // Corrected: getDestinationId()
                    // --- Arrived at FINAL destination ---
                    // Differentiate logging based on packet type
                    if (packet.getType() == DataPacket.PacketType.ALERT) {
                        logToFrontend(String.format("SERVER ALERT: Received %s from %s. (Total Hops: %d)",
                                packet.getData(), packet.getSourceId(), packet.getHopCount()), true);
                    } else if (packet.getType() == DataPacket.PacketType.HEARTBEAT) {
                        logToFrontend(String.format("SERVER: Received HEARTBEAT from %s. (Total Hops: %d)",
                                packet.getSourceId(), packet.getHopCount()));
                    }
                    packets.remove(packet); // Remove packet after processing
                } else {
                    // --- Arrived at intermediate node, find next hop ---
                    NetworkNode newNextHop = packet.getPath().poll(); // Get next node from path
                    if (newNextHop != null) {
                        packet.setCurrentTarget(newNextHop);

                        // Don't log every single relay for heartbeats to reduce spam
                        if (packet.getType() == DataPacket.PacketType.ALERT) {
                            logToFrontend(String.format("Packet %s relayed at %s, next hop %s",
                                    packet.getPacketId(), nextHop.getNodeId(), newNextHop.getNodeId()));
                        }

                    } else {
                        // Path is empty but we're not at the destination (shouldn't happen)
                        logToFrontend(String.format("Packet %s reached %s but path is empty. Dropping.",
                                packet.getPacketId(), nextHop.getNodeId()), true);
                        packets.remove(packet);
                    }
                }
            } else {
                // --- Move towards next hop ---
                packet.setX(packet.getX() + (dx / dist) * speed);
                packet.setY(packet.getY() + (dy / dist) * speed);
            }
        }
    }

    /**
     * Reroutes a packet whose path has become invalid (e.g., target node deactivated).
     */
    private void reroutePacket(DataPacket packet) {
        NetworkNode source = nodes.get(packet.getSourceId());
        if (source == null || !source.isActive()) {
            logToFrontend(String.format("Packet %s source %s is no longer active. Dropping packet.",
                    packet.getPacketId(), packet.getSourceId()), true);
            packets.remove(packet);
            return;
        }

        Queue<NetworkNode> newPath = findShortestPath(packet.getSourceId(), packet.getDestinationId()); // Corrected: getDestinationId()
        if (newPath == null || newPath.isEmpty()) {
            logToFrontend(String.format("No new path found for packet %s. Dropping.", packet.getPacketId()), true);
            packets.remove(packet);
            return;
        }

        // Reset the packet to its source and give it the new path
        newPath.poll(); // Discard self
        NetworkNode firstHop = newPath.poll();

        if (firstHop == null) {
            logToFrontend(String.format("New path for packet %s is empty. Dropping.", packet.getPacketId()), true);
            packets.remove(packet);
            return;
        }

        String pathString = source.getNodeId() + " -> " + firstHop.getNodeId() + " -> " +
                newPath.stream().map(NetworkNode::getNodeId).collect(Collectors.joining(" -> "));
        logToFrontend("New path: " + pathString);

        packet.setX(source.getX());
        packet.setY(source.getY());
        packet.setCurrentTarget(firstHop);
        packet.getPath().clear(); // Clear old, invalid path
        packet.getPath().addAll(newPath); // Add new path
    }


    /**
     * Toggles a node's active state. Called by the Controller.
     */
    public void toggleNodeActive(String nodeId) {
        NetworkNode node = nodes.get(nodeId);
        // Can't deactivate the server
        if (node != null && !node.getNodeType().equals("SERVER")) {
            node.setActive(!node.isActive());
            logToFrontend(String.format("Node %s has been %s.",
                    nodeId, node.isActive() ? "ACTIVATED" : "DEACTIVATED"), true);

            // Critical Step: Must rediscover neighbors for all nodes
            discoverNeighbors();
        } else {
            logToFrontend("Error: Cannot toggle node " + nodeId, true);
        }
    }


    /**
     * Creates and sends a new CBRN packet from the sensor.
     * Called by the Controller.
     */
    public void triggerCbrnEvent() {
        // We must check if the sensorNodeId is valid, as it's now dynamic
        if (this.sensorNodeId == null) {
            logToFrontend("No sensor node defined. Cannot trigger event.", true);
            return;
        }

        NetworkNode sensor = nodes.get(sensorNodeId);
        if (sensor == null || !sensor.isActive()) {
            logToFrontend("Sensor " + sensorNodeId + " is inactive or missing. Cannot trigger event.", true);
            return;
        }

        logToFrontend("💥 CBRN Event triggered at " + sensorNodeId + "! Finding path...");
        Queue<NetworkNode> path = findShortestPath(sensorNodeId, serverNodeId);

        if (path == null || path.isEmpty()) {
            logToFrontend("No path found from " + sensorNodeId + " to " + serverNodeId, true);
            return;
        }

        // The path includes the start node, so we poll it to get the first hop.
        path.poll(); // Discard self
        NetworkNode firstHop = path.poll(); // This is the first target

        if (firstHop == null) {
            logToFrontend("No first hop found (sensor may be isolated).", true);
            return;
        }

        // Log the full path for clarity
        String pathString = sensorNodeId + " -> " + firstHop.getNodeId() + " -> " +
                path.stream().map(NetworkNode::getNodeId).collect(Collectors.joining(" -> "));
        logToFrontend("Path found: " + pathString);

        // Create the payload and packet
        CbrnData payload = new CbrnData("CHEMICAL_AGENT_SARIN", 50.0, "47.60, -122.33");
        DataPacket packet = new DataPacket(
                UUID.randomUUID().toString().substring(0, 4), // Short random ID
                sensorNodeId,
                serverNodeId,
                System.currentTimeMillis(),
                payload,
                path, // The rest of the path
                DataPacket.PacketType.ALERT // Set the type
        );
        packet.setX(sensor.getX()); // Start at the sensor
        packet.setY(sensor.getY());
        packet.setCurrentTarget(firstHop); // Set the first target

        packets.add(packet);
    }

    /**
     * Finds the shortest path using Breadth-First Search (BFS).
     * This method respects the 'active' state of nodes.
     */
    private Queue<NetworkNode> findShortestPath(String startId, String endId) {
        NetworkNode startNode = nodes.get(startId);
        NetworkNode endNode = nodes.get(endId);

        if (startNode == null || endNode == null) return null;

        Queue<List<NetworkNode>> queue = new LinkedList<>();
        Set<NetworkNode> visited = new HashSet<>();

        List<NetworkNode> startPath = new ArrayList<>();
        startPath.add(startNode);
        queue.add(startPath);
        visited.add(startNode);

        while (!queue.isEmpty()) {
            List<NetworkNode> currentPath = queue.poll();
            NetworkNode currentNode = currentPath.get(currentPath.size() - 1);

            if (currentNode.equals(endNode)) {
                return new LinkedList<>(currentPath); // Found it!
            }

            for (NetworkNode neighbor : currentNode.getNeighbors()) {
                // Only traverse to neighbors that are active and not yet visited
                if (neighbor.isActive() && !visited.contains(neighbor)) {
                    visited.add(neighbor);
                    List<NetworkNode> newPath = new ArrayList<>(currentPath);
                    newPath.add(neighbor);
                    queue.add(newPath);
                }
            }
        }
        return null; // No path found
    }

    /**
     * Broadcasts the full simulation state to all connected web clients.
     */
    public void broadcastSimulationState() {
        // 1. Create DTOs for all nodes
        List<SimulationStateDTO.NodeDTO> nodeDTOs = nodes.values().stream()
                .map(node -> new SimulationStateDTO.NodeDTO(
                        node.getNodeId(),
                        node.getX(),
                        node.getY(),
                        node.getColor(),
                        node.isActive() // Pass active state to frontend
                )).collect(Collectors.toList());

        // 2. Create DTOs for all packets
        List<SimulationStateDTO.PacketDTO> packetDTOs = packets.stream()
                .map(packet -> new SimulationStateDTO.PacketDTO(
                        packet.getPacketId(),
                        packet.getX(),
                        packet.getY(),
                        packet.getType().name() // Send the enum name as a string
                )).collect(Collectors.toList());

        // 3. Create DTOs for all links (only between active nodes)
        List<SimulationStateDTO.LinkDTO> linkDTOs = new ArrayList<>();
        for (NetworkNode node : nodes.values()) {
            if (node.isActive()) {
                for (NetworkNode neighbor : node.getNeighbors()) {
                    // Add link only once (to avoid drawing it twice)
                    if (node.hashCode() < neighbor.hashCode()) {
                        linkDTOs.add(new SimulationStateDTO.LinkDTO(node.getNodeId(), neighbor.getNodeId()));
                    }
                }
            }
        }

        // 4. Send the complete state to the /topic/simulation-state
        SimulationStateDTO state = new SimulationStateDTO(nodeDTOs, packetDTOs, linkDTOs);
        messagingTemplate.convertAndSend("/topic/simulation-state", state);
    }

    /**
     * Helper method to send a log message to the frontend.
     */
    private void logToFrontend(String message, boolean isError) {
        System.out.println(message); // Also log to backend console
        messagingTemplate.convertAndSend("/topic/logs", new LogMessage(message, isError));
    }

    /**
     * Overloaded helper for non-error logs.
     */
    private void logToFrontend(String message) {
        logToFrontend(message, false);
    }
}

