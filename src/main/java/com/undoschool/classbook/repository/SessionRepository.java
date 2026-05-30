package com.undoschool.classbook.repository;

import com.undoschool.classbook.entity.Session;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SessionRepository extends JpaRepository<Session, Long> {

    List<Session> findByOfferingIdOrderByStartTimeUtcAsc(Long offeringId);

    /**
     * Count sessions of the target offering that overlap with any session
     * already booked by this parent. Uses half-open interval overlap:
     * A overlaps B iff A.start < B.end AND A.end > B.start
     */
    @Query(value = """
            SELECT COUNT(*) FROM sessions new_s
            WHERE new_s.offering_id = :offeringId
              AND EXISTS (
                  SELECT 1
                  FROM sessions existing_s
                  JOIN bookings b ON b.offering_id = existing_s.offering_id
                  WHERE b.parent_id = :parentId
                    AND b.status = 'ACTIVE'
                    AND new_s.start_time_utc < existing_s.end_time_utc
                    AND new_s.end_time_utc   > existing_s.start_time_utc
              )
            """, nativeQuery = true)
    long countConflictingSessions(@Param("offeringId") Long offeringId,
                                  @Param("parentId") Long parentId);
}
