package com.proj.cbrnmesh.model;

import com.proj.cbrnmesh.core.NetworkNode;
import java.util.Queue;

/**
 * Represents a data packet moving through the network.
 * This is a class (not a record) because its state (x, y, path) is mutable.
 */
public class DataPacket {

    // Enum to define packet types
    public enum PacketType {
        ALERT,
        HEARTBEAT
    }

    private final String packetId;
    private final String sourceId;
    private final String destinationId;
    private final long timestamp;
    private final CbrnData data; // Can be null for non-alert packets
    private final PacketType type; // The new field

    // Mutable state for simulation
    private double x, y; // Current position on the canvas
    private int hopCount = 0;
    private Queue<NetworkNode> path; // The planned route
    private NetworkNode currentTarget; // The *next* node it's moving towards

    public DataPacket(String packetId, String sourceId, String destinationId, long timestamp, CbrnData data, Queue<NetworkNode> path, PacketType type) {
        this.packetId = packetId;
        this.sourceId = sourceId;
        this.destinationId = destinationId;
        this.timestamp = timestamp;
        this.data = data;
        this.path = path;
        this.type = type; // Set the type
    }

    // --- Getters ---
    public String getPacketId() { return packetId; }
    public String getSourceId() { return sourceId; }
    public String getDestinationId() { return destinationId; }
    public CbrnData getData() { return data; }
    public double getX() { return x; }
    public double getY() { return y; }
    public int getHopCount() { return hopCount; }
    public Queue<NetworkNode> getPath() { return path; }
    public NetworkNode getCurrentTarget() { return currentTarget; }
    public PacketType getType() { return type; } // Getter for the type

    // --- Setters for Simulation ---
    public void setX(double x) { this.x = x; }
    public void setY(double y) { this.y = y; }
    public void setCurrentTarget(NetworkNode target) { this.currentTarget = target; }
    public void incrementHopCount() { this.hopCount++; }
}

