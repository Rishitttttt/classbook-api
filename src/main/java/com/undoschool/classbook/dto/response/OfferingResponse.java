package com.undoschool.classbook.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.List;

@Data
@Builder
public class OfferingResponse {
    private Long id;
    private String title;
    private String description;
    private Long teacherId;
    private String teacherName;
    private Integer maxStudents;
    private Integer bookedCount;
    private Integer availableSpots;
    private Instant createdAt;
    private List<SessionResponse> sessions;
}
