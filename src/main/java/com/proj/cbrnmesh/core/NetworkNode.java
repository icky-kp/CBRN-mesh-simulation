package com.proj.cbrnmesh.core;



import com.proj.cbrnmesh.model.DataPacket;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Queue;
import java.util.concurrent.LinkedBlockingQueue;

/**
 * Represents a single node in the mesh network.
 * It can be a sensor, a router, or a command server.
 */
public class NetworkNode {

    private final String nodeId;
    private final double x, y; // Position
    private String color; // Visual identifier
    private final double range; // Communication range
    private boolean active = true; // Field to toggle node on/off

    private final List<NetworkNode> neighbors = new ArrayList<>();
    private final Queue<DataPacket> messageQueue = new LinkedBlockingQueue<>();
    private String nodeType; // "SERVER", "SENSOR", "NODE"

    public NetworkNode(String nodeId, double x, double y, double range, String nodeType, String color) {
        this.nodeId = nodeId;
        this.x = x;
        this.y = y;
        this.range = range;
        this.nodeType = nodeType;
        this.color = color;
    }

    // --- Getters ---
    public String getNodeId() { return nodeId; }
    public double getX() { return x; }
    public double getY() { return y; }
    public double getRange() { return range; }
    public List<NetworkNode> getNeighbors() { return neighbors; }
    public String getNodeType() { return nodeType; }
    public String getColor() { return color; }

    // --- Getter and Setter for active status ---
    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
        if (!active) {
            // If deactivated, clear its neighbors
            this.neighbors.clear();
        }
    }

    // --- Setters for promoting node ---
    public void setNodeType(String nodeType) {
        this.nodeType = nodeType;
    }

    public void setColor(String color) {
        this.color = color;
    }


    // --- Neighbor and Queue Management ---
    public void addNeighbor(NetworkNode node) {
        if (this.active && node.isActive()) {
            this.neighbors.add(node);
        }
    }
    public void clearNeighbors() { this.neighbors.clear(); }
    public void enqueuePacket(DataPacket packet) { this.messageQueue.add(packet); }
    public DataPacket dequeuePacket() { return this.messageQueue.poll(); }

    // --- Utility ---
    @Override
    public String toString() { return "Node-" + nodeId; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        NetworkNode that = (NetworkNode) o;
        return nodeId.equals(that.nodeId);
    }

    @Override
    public int hashCode() { return Objects.hash(nodeId); }
}

