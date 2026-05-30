package com.undoschool.classbook.dto.request;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class CreateOfferingRequest {

    @NotBlank(message = "Title is required")
    private String title;

    private String description;

    @NotNull(message = "maxStudents is required")
    @Min(value = 1, message = "maxStudents must be at least 1")
    @Max(value = 1000, message = "maxStudents cannot exceed 1000")
    private Integer maxStudents;
}
