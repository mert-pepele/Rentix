package com.rentix.repository;

import com.rentix.model.Reservation;
import com.rentix.model.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    List<Reservation> findByCustomerUsernameOrderByStartDateDesc(String username);

    List<Reservation> findByCarIdAndStatusInOrderByStartDate(Long carId, Collection<ReservationStatus> statuses);

    List<Reservation> findByStatusOrderByStartDate(ReservationStatus status);

    boolean existsByCarId(Long carId);

    @Query("select count(r) from Reservation r where r.car.id = :carId and r.status in :statuses "
            + "and r.startDate < :endDate and r.endDate > :startDate")
    long countOverlapping(@Param("carId") Long carId,
                          @Param("startDate") LocalDate startDate,
                          @Param("endDate") LocalDate endDate,
                          @Param("statuses") Collection<ReservationStatus> statuses);
}