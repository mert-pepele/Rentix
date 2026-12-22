package com.rentix.repository;

import com.rentix.model.Reservation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    List<Reservation> findByCustomerUsernameOrderByStartDateDesc(String username);
}