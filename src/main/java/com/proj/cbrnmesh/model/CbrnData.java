package com.proj.cbrnmesh.model;

/**
 * Represents the core CBRN data payload.
 * A Record is perfect here as it's an immutable data carrier.
 */

/**
 * Represents the CBRN payload of a packet.
 * Using a Java Record for a simple, immutable data carrier.
 */
public record CbrnData(
        String agentType,    // e.g., "CHEMICAL_AGENT_SARIN"
        double concentration, // e.g., 50.0 (ppm)
        String location      // e.g., "47.60, -122.33"
) {
    @Override
    public String toString() {
        return String.format("CBRN_ALERT[Type: %s, Conc: %.2f, Loc: %s]",
                agentType, concentration, location);
    }
}
