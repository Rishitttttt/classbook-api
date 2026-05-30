package com.undoschool.classbook.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.Instant;

@Data
public class AddSessionRequest {

    /**
     * Session start time as ISO-8601 string (e.g. "2024-06-07T18:00:00+05:30").
     * Stored as UTC internally.
     */
    @NotNull(message = "startTime is required")
    private Instant startTime;

    /**
     * Session end time as ISO-8601 string. Must be after startTime.
     */
    @NotNull(message = "endTime is required")
    private Instant endTime;
}
