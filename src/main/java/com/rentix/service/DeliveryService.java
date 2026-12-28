package com.rentix.service;

import com.rentix.model.Car;
import com.rentix.model.CarStatus;
import com.rentix.model.Reservation;
import com.rentix.model.ReservationStatus;
import com.rentix.repository.CarRepository;
import com.rentix.repository.ReservationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class DeliveryService {

    private final ReservationRepository reservationRepository;
    private final CarRepository carRepository;
    private final PriceCalculator priceCalculator;

    public DeliveryService(ReservationRepository reservationRepository, CarRepository carRepository,
                           PriceCalculator priceCalculator) {
        this.reservationRepository = reservationRepository;
        this.carRepository = carRepository;
        this.priceCalculator = priceCalculator;
    }

    public List<Reservation> findWaitingForPickup() {
        return reservationRepository.findByStatusOrderByStartDate(ReservationStatus.REZERVE);
    }

    public List<Reservation> findWaitingForReturn() {
        return reservationRepository.findByStatusOrderByStartDate(ReservationStatus.AKTIF);
    }

    @Transactional
    public Reservation pickup(Long reservationId, LocalDate today) {
        Reservation reservation = findReservation(reservationId);

        if (reservation.getStatus() != ReservationStatus.REZERVE) {
            throw new IllegalArgumentException("Sadece REZERVE durumundaki rezervasyon teslim edilebilir.");
        }

        if (today.isBefore(reservation.getStartDate())) {
            throw new IllegalArgumentException("Araç, rezervasyon başlangıç tarihinden önce teslim edilemez.");
        }

        if (!today.isBefore(reservation.getEndDate())) {
            throw new IllegalArgumentException("Rezervasyon süresi geçmiş, araç teslim edilemez.");
        }

        Car car = reservation.getCar();
        if (car.getStatus() != CarStatus.MUSAIT) {
            throw new IllegalArgumentException("Araç şu an teslim edilemez. Araç durumu: " + car.getStatus());
        }

        reservation.setPickupMileage(car.getMileage());
        reservation.setStatus(ReservationStatus.AKTIF);
        car.setStatus(CarStatus.KIRADA);

        carRepository.save(car);
        return reservationRepository.save(reservation);
    }

    @Transactional
    public Reservation returnCar(Long reservationId, int returnMileage, LocalDate returnDate) {
        Reservation reservation = findReservation(reservationId);

        if (reservation.getStatus() != ReservationStatus.AKTIF) {
            throw new IllegalArgumentException("Sadece AKTIF durumundaki rezervasyonun iadesi alınabilir.");
        }

        if (returnMileage < reservation.getPickupMileage()) {
            throw new IllegalArgumentException("İade kilometresi teslim kilometresinden küçük olamaz.");
        }

        if (returnDate.isBefore(reservation.getStartDate())) {
            throw new IllegalArgumentException("İade tarihi başlangıç tarihinden önce olamaz.");
        }

        Car car = reservation.getCar();
        double lateFee = priceCalculator.calculateLateFee(car.getDailyPrice(), reservation.getEndDate(), returnDate);

        reservation.setReturnMileage(returnMileage);
        reservation.setActualReturnDate(returnDate);
        reservation.setLateFee(lateFee);
        reservation.setStatus(ReservationStatus.TAMAMLANDI);
        car.setMileage(returnMileage);
        car.setStatus(CarStatus.MUSAIT);

        carRepository.save(car);
        return reservationRepository.save(reservation);
    }

    private Reservation findReservation(Long id) {
        return reservationRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Rezervasyon bulunamadı: " + id));
    }
}