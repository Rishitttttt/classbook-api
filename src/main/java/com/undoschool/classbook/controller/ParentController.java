package com.undoschool.classbook.controller;

import com.undoschool.classbook.dto.response.BookingResponse;
import com.undoschool.classbook.dto.response.OfferingResponse;
import com.undoschool.classbook.service.ParentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/parent")
@RequiredArgsConstructor
@Tag(name = "Parent", description = "Parent-only endpoints")
@SecurityRequirement(name = "bearerAuth")
public class ParentController {

    private final ParentService parentService;

    @GetMapping("/offerings")
    @Operation(summary = "Browse available offerings (sessions shown in parent's timezone)")
    public List<OfferingResponse> getAvailableOfferings(@AuthenticationPrincipal UserDetails user) {
        return parentService.getAvailableOfferings(user.getUsername());
    }

    @PostMapping("/bookings/{offeringId}")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Book an offering — all sessions booked atomically")
    public BookingResponse bookOffering(@AuthenticationPrincipal UserDetails user,
                                        @PathVariable Long offeringId) {
        return parentService.bookOffering(user.getUsername(), offeringId);
    }

    @GetMapping("/bookings")
    @Operation(summary = "Get all active bookings (sessions shown in parent's timezone)")
    public List<BookingResponse> getMyBookings(@AuthenticationPrincipal UserDetails user) {
        return parentService.getMyBookings(user.getUsername());
    }
}
