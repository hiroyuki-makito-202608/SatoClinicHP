package jp.satoclinic.backend.appointment;

import java.time.LocalDateTime;

public record AppointmentRecord(String bookingNumber, String name, String phone, String email,
                                LocalDateTime startsAt, LocalDateTime createdAt) {}
