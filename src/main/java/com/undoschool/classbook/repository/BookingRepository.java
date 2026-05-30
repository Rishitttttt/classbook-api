package com.undoschool.classbook.repository;

import com.undoschool.classbook.entity.Booking;
import com.undoschool.classbook.entity.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByParentIdAndStatus(Long parentId, BookingStatus status);

    long countByOfferingIdAndStatus(Long offeringId, BookingStatus status);

    boolean existsByParentIdAndOfferingId(Long parentId, Long offeringId);
}
