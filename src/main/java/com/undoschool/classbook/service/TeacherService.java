package com.undoschool.classbook.service;

import com.undoschool.classbook.dto.request.AddSessionRequest;
import com.undoschool.classbook.dto.request.CreateOfferingRequest;
import com.undoschool.classbook.dto.response.OfferingResponse;
import com.undoschool.classbook.dto.response.SessionResponse;
import com.undoschool.classbook.entity.*;
import com.undoschool.classbook.exception.NotFoundException;
import com.undoschool.classbook.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TeacherService {

    private final OfferingRepository offeringRepository;
    private final SessionRepository sessionRepository;
    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;

    @Transactional
    public OfferingResponse createOffering(String teacherEmail, CreateOfferingRequest req) {
        User teacher = getUser(teacherEmail);
        Offering offering = Offering.builder()
                .title(req.getTitle())
                .description(req.getDescription())
                .teacher(teacher)
                .maxStudents(req.getMaxStudents())
                .build();
        offering = offeringRepository.save(offering);
        return toOfferingResponse(offering, List.of(), 0);
    }

    @Transactional
    public SessionResponse addSession(String teacherEmail, Long offeringId, AddSessionRequest req) {
        User teacher = getUser(teacherEmail);
        Offering offering = offeringRepository.findById(offeringId)
                .orElseThrow(() -> new NotFoundException("Offering not found: " + offeringId));

        if (!offering.getTeacher().getId().equals(teacher.getId())) {
            throw new IllegalArgumentException("Offering does not belong to this teacher");
        }
        if (!req.getEndTime().isAfter(req.getStartTime())) {
            throw new IllegalArgumentException("endTime must be after startTime");
        }

        Session session = Session.builder()
                .offering(offering)
                .startTimeUtc(req.getStartTime())
                .endTimeUtc(req.getEndTime())
                .build();
        session = sessionRepository.save(session);
        return toSessionResponse(session, ZoneOffset.UTC.getId());
    }

    @Transactional(readOnly = true)
    public List<OfferingResponse> getTeacherOfferings(String teacherEmail) {
        User teacher = getUser(teacherEmail);
        return offeringRepository.findByTeacherId(teacher.getId()).stream()
                .map(o -> {
                    List<Session> sessions = sessionRepository.findByOfferingIdOrderByStartTimeUtcAsc(o.getId());
                    int booked = (int) bookingRepository.countByOfferingIdAndStatus(o.getId(), BookingStatus.ACTIVE);
                    return toOfferingResponse(o, sessions, booked);
                })
                .toList();
    }

    private User getUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("User not found: " + email));
    }

    private OfferingResponse toOfferingResponse(Offering o, List<Session> sessions, int booked) {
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
                        .map(s -> toSessionResponse(s, ZoneOffset.UTC.getId()))
                        .toList())
                .build();
    }

    public static SessionResponse toSessionResponse(Session s, String timezone) {
        ZoneId zone = ZoneId.of(timezone);
        return SessionResponse.builder()
                .id(s.getId())
                .offeringId(s.getOffering().getId())
                .startTime(s.getStartTimeUtc().atZone(zone))
                .endTime(s.getEndTimeUtc().atZone(zone))
                .build();
    }
}
