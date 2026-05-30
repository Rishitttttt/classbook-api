package com.undoschool.classbook.controller;

import com.undoschool.classbook.dto.request.AddSessionRequest;
import com.undoschool.classbook.dto.request.CreateOfferingRequest;
import com.undoschool.classbook.dto.response.OfferingResponse;
import com.undoschool.classbook.dto.response.SessionResponse;
import com.undoschool.classbook.service.TeacherService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/teacher")
@RequiredArgsConstructor
@Tag(name = "Teacher", description = "Teacher-only endpoints")
@SecurityRequirement(name = "bearerAuth")
public class TeacherController {

    private final TeacherService teacherService;

    @PostMapping("/offerings")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new offering")
    public OfferingResponse createOffering(@AuthenticationPrincipal UserDetails user,
                                           @Valid @RequestBody CreateOfferingRequest req) {
        return teacherService.createOffering(user.getUsername(), req);
    }

    @PostMapping("/offerings/{offeringId}/sessions")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a session to an offering")
    public SessionResponse addSession(@AuthenticationPrincipal UserDetails user,
                                      @PathVariable Long offeringId,
                                      @Valid @RequestBody AddSessionRequest req) {
        return teacherService.addSession(user.getUsername(), offeringId, req);
    }

    @GetMapping("/offerings")
    @Operation(summary = "Get all offerings created by this teacher")
    public List<OfferingResponse> getOfferings(@AuthenticationPrincipal UserDetails user) {
        return teacherService.getTeacherOfferings(user.getUsername());
    }
}
