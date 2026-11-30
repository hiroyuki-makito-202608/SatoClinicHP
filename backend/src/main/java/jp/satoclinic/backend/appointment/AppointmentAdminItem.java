package jp.satoclinic.backend.appointment;

import java.time.LocalDateTime;

public record AppointmentAdminItem(String bookingNumber, String name, String phone, String email,
                                   AppointmentType appointmentType, LocalDateTime startsAt, LocalDateTime createdAt) {
    static AppointmentAdminItem from(AppointmentRecord record) {
        return new AppointmentAdminItem(record.bookingNumber(), record.name(), record.phone(), record.email(),
                record.appointmentType(), record.startsAt(), record.createdAt());
    }
}
