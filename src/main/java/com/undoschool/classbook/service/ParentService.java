package com.undoschool.classbook.service;

import com.undoschool.classbook.dto.response.BookingResponse;
import com.undoschool.classbook.dto.response.OfferingResponse;
import com.undoschool.classbook.dto.response.SessionResponse;
import com.undoschool.classbook.entity.*;
import com.undoschool.classbook.exception.ConflictException;
import com.undoschool.classbook.exception.NotFoundException;
import com.undoschool.classbook.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneId;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ParentService {

    private final OfferingRepository offeringRepository;
    private final SessionRepository sessionRepository;
    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<OfferingResponse> getAvailableOfferings(String parentEmail) {
        User parent = getUser(parentEmail);
        ZoneId zone = ZoneId.of(parent.getTimezone());

        return offeringRepository.findAll().stream()
                .map(o -> {
                    List<Session> sessions = sessionRepository.findByOfferingIdOrderByStartTimeUtcAsc(o.getId());
                    int booked = (int) bookingRepository.countByOfferingIdAndStatus(o.getId(), BookingStatus.ACTIVE);
                    return toOfferingResponse(o, sessions, booked, zone);
                })
                .filter(o -> o.getAvailableSpots() > 0)
                .toList();
    }

    /**
     * Books an entire offering for a parent.
     *
     * Concurrency strategy — two pessimistic locks acquired in fixed order:
     *   1. Lock offering row   → prevents simultaneous over-capacity bookings
     *   2. Lock parent user row → serializes concurrent requests from same parent,
     *      ensuring the conflict-detection query sees all committed bookings
     */
    @Transactional
    public BookingResponse bookOffering(String parentEmail, Long offeringId) {
        User parent = getUser(parentEmail);
        ZoneId zone = ZoneId.of(parent.getTimezone());

        // Lock offering first (consistent ordering avoids deadlocks)
        Offering offering = offeringRepository.findByIdForUpdate(offeringId)
                .orElseThrow(() -> new NotFoundException("Offering not found: " + offeringId));

        // Lock parent user row to serialize concurrent booking attempts by the same parent
        userRepository.findByIdForUpdate(parent.getId());

        if (bookingRepository.existsByParentIdAndOfferingId(parent.getId(), offeringId)) {
            throw new ConflictException("You have already booked this offering");
        }

        long currentBookings = bookingRepository.countByOfferingIdAndStatus(offeringId, BookingStatus.ACTIVE);
        if (currentBookings >= offering.getMaxStudents()) {
            throw new ConflictException("Offering is fully booked (capacity: " + offering.getMaxStudents() + ")");
        }

        long conflicts = sessionRepository.countConflictingSessions(offeringId, parent.getId());
        if (conflicts > 0) {
            throw new ConflictException(
                    conflicts + " session(s) in this offering overlap with your existing bookings");
        }

        Booking booking = Booking.builder()
                .parent(parent)
                .offering(offering)
                .status(BookingStatus.ACTIVE)
                .build();
        booking = bookingRepository.save(booking);

        List<Session> sessions = sessionRepository.findByOfferingIdOrderByStartTimeUtcAsc(offeringId);
        return toBookingResponse(booking, sessions, zone);
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> getMyBookings(String parentEmail) {
        User parent = getUser(parentEmail);
        ZoneId zone = ZoneId.of(parent.getTimezone());

        return bookingRepository.findByParentIdAndStatus(parent.getId(), BookingStatus.ACTIVE).stream()
                .map(b -> {
                    List<Session> sessions = sessionRepository
                            .findByOfferingIdOrderByStartTimeUtcAsc(b.getOffering().getId());
                    return toBookingResponse(b, sessions, zone);
                })
                .toList();
    }

    private User getUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("User not found: " + email));
    }

    private OfferingResponse toOfferingResponse(Offering o, List<Session> sessions, int booked, ZoneId zone) {
        return OfferingResponse.builder()
                .id(o.getId())
                .title(o.getTitle())
                .description(o.getDescription())
                .teacherId(o.getTeacher().getId())
                .teacherName(o.getTeacher().getName())
                .maxStudents(o.getMaxStudents())
                .bookedCount(booked)
                .availableSpots(o.getMaxStudents() - booked)
                .createdAt(o.getCreatedAt())
                .sessions(sessions.stream()
                        .map(s -> TeacherService.toSessionResponse(s, zone.getId()))
                        .toList())
                .build();
    }

    private BookingResponse toBookingResponse(Booking b, List<Session> sessions, ZoneId zone) {
        return BookingResponse.builder()
                .id(b.getId())
                .offeringId(b.getOffering().getId())
                .offeringTitle(b.getOffering().getTitle())
                .status(b.getStatus().name())
                .bookedAt(b.getBookedAt())
                .sessions(sessions.stream()
                        .map(s -> TeacherService.toSessionResponse(s, zone.getId()))
                        .toList())
                .build();
    }
}
