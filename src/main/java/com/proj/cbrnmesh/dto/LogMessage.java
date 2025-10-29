package com.proj.cbrnmesh.dto;



/**
 * A simple DTO for sending a log message to the frontend.
 */

/**
 * DTO for sending a log message to the frontend.
 * @param message The log content
 * @param error True if this is an error/alert
 */
public record LogMessage(String message, boolean error) {
}
