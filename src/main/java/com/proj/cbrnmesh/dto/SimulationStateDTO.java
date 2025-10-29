package com.proj.cbrnmesh.dto;

import java.util.List;

/**
 * A Data Transfer Object (DTO) that represents the complete state of
 * the simulation to be sent to the frontend.
 */
public record SimulationStateDTO(
        List<NodeDTO> nodes,
        List<PacketDTO> packets,
        List<LinkDTO> links
) {
    /**
     * DTO for a single node.
     */
    public record NodeDTO(String id, double x, double y, String color, boolean active) {}

    /**
     * DTO for a single packet.
     * Added 'type' field to be sent to the frontend.
     */
    public record PacketDTO(String id, double x, double y, String type) {}

    /**
     * DTO for a link between two nodes.
     */
    public record LinkDTO(String from, String to) {}
}

