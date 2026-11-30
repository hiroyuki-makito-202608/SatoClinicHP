package jp.satoclinic.backend.appointment;

import java.time.LocalDate;
import java.time.LocalTime;

public record AppointmentConfirmation(String bookingNumber, String name, AppointmentType appointmentType, LocalDate date,
                                     LocalTime startTime, LocalTime endTime, Boolean notificationSent,
                                     boolean mailNotificationsEnabled) {
    static AppointmentConfirmation from(AppointmentRecord record, Boolean notificationSent,
                                        boolean mailNotificationsEnabled) {
        return new AppointmentConfirmation(record.bookingNumber(), record.name(), record.appointmentType(), record.startsAt().toLocalDate(),
                record.startsAt().toLocalTime(), record.startsAt().toLocalTime().plusMinutes(20), notificationSent,
                mailNotificationsEnabled);
    }
}
