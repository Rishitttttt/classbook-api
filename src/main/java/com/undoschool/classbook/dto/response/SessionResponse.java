package com.undoschool.classbook.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.ZonedDateTime;

@Data
@Builder
public class SessionResponse {
    private Long id;
    private Long offeringId;
    private ZonedDateTime startTime;
    private ZonedDateTime endTime;
}
