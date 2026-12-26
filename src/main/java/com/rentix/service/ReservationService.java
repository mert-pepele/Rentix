package com.rentix.service;

import com.rentix.dto.PriceDetail;
import com.rentix.model.Car;
import com.rentix.model.CarStatus;
import com.rentix.model.Reservation;
import com.rentix.model.ReservationStatus;
import com.rentix.model.Role;
import com.rentix.model.User;
import com.rentix.repository.CarRepository;
import com.rentix.repository.ReservationRepository;
import com.rentix.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class ReservationService {

    public static final List<ReservationStatus> ACTIVE_STATUSES =
            List.of(ReservationStatus.REZERVE, ReservationStatus.AKTIF);
    public static final int FULL_REFUND_DAYS = 2;
    public static final double LATE_CANCEL_REFUND_RATE = 0.5;

    private final ReservationRepository reservationRepository;
    private final UserRepository userRepository;
    private final CarRepository carRepository;
    private final PriceCalculator priceCalculator;

    public ReservationService(ReservationRepository reservationRepository, UserRepository userRepository,
                              CarRepository carRepository, PriceCalculator priceCalculator) {
        this.reservationRepository = reservationRepository;
        this.userRepository = userRepository;
        this.carRepository = carRepository;
        this.priceCalculator = priceCalculator;
    }

    public Reservation create(String username, Long carId, LocalDate startDate, LocalDate endDate,
                              boolean fullInsurance, boolean childSeat, LocalDate today) {
        User customer = userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("Kullanıcı bulunamadı: " + username));

        if (customer.getRole() != Role.MUSTERI) {
            throw new IllegalArgumentException("Sadece müşteriler rezervasyon yapabilir.");
        }

        Car car = carRepository.findById(carId)
                .orElseThrow(() -> new IllegalArgumentException("Araç bulunamadı: " + carId));

        if (car.getStatus() == CarStatus.BAKIMDA) {
            throw new IllegalArgumentException("Bakımdaki bir araç kiralanamaz.");
        }

        if (startDate != null && startDate.isBefore(today)) {
            throw new IllegalArgumentException("Geçmiş bir tarih için rezervasyon yapılamaz.");
        }

        PriceDetail price = priceCalculator.calculate(car.getDailyPrice(), startDate, endDate,
                fullInsurance, childSeat);

        if (reservationRepository.countOverlapping(carId, startDate, endDate, ACTIVE_STATUSES) > 0) {
            throw new IllegalArgumentException("Araç seçilen tarihlerde dolu.");
        }

        Reservation reservation = new Reservation(customer, car, startDate, endDate,
                fullInsurance, childSeat, price.getTotalPrice());

        return reservationRepository.save(reservation);
    }

    public Reservation findById(Long id) {
        return reservationRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Rezervasyon bulunamadı: " + id));
    }

    public List<Reservation> findActiveByCar(Long carId) {
        return reservationRepository.findByCarIdAndStatusInOrderByStartDate(carId, ACTIVE_STATUSES);
    }

    public List<Reservation> findByCustomer(String username) {
        return reservationRepository.findByCustomerUsernameOrderByStartDateDesc(username);
    }

    public double calculateRefund(Reservation reservation, LocalDate today) {
        long daysUntilStart = ChronoUnit.DAYS.between(today, reservation.getStartDate());

        if (daysUntilStart >= FULL_REFUND_DAYS) {
            return reservation.getTotalPrice();
        }

        return Math.round(reservation.getTotalPrice() * LATE_CANCEL_REFUND_RATE * 100) / 100.0;
    }

    public Reservation cancel(Long reservationId, String username, LocalDate today) {
        Reservation reservation = findById(reservationId);

        if (!reservation.getCustomer().getUsername().equals(username)) {
            throw new IllegalArgumentException("Bu rezervasyon size ait değil.");
        }

        if (reservation.getStatus() != ReservationStatus.REZERVE) {
            throw new IllegalArgumentException("Sadece REZERVE durumundaki rezervasyonlar iptal edilebilir.");
        }

        if (reservation.getStartDate().isBefore(today)) {
            throw new IllegalArgumentException("Başlangıç tarihi geçmiş bir rezervasyon iptal edilemez.");
        }

        reservation.setRefundAmount(calculateRefund(reservation, today));
        reservation.setStatus(ReservationStatus.IPTAL);
        return reservationRepository.save(reservation);
    }
}