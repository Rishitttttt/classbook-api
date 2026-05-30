package com.undoschool.classbook.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.List;

@Data
@Builder
public class BookingResponse {
    private Long id;
    private Long offeringId;
    private String offeringTitle;
    private String status;
    private Instant bookedAt;
    private List<SessionResponse> sessions;
}
