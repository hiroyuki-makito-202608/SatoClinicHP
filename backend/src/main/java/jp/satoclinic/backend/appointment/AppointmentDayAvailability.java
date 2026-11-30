package jp.satoclinic.backend.appointment;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record AppointmentDayAvailability(LocalDate date, List<Slot> slots) {
    public record Slot(LocalTime startTime, LocalTime endTime, boolean available) {}
}
