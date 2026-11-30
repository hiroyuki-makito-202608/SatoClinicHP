package jp.satoclinic.backend.appointment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;

public record AppointmentChangeRequest(
        @NotBlank @Pattern(regexp = "[A-F0-9]{12}") String bookingNumber,
        @NotBlank @Size(max = 30) String phone,
        @NotNull LocalDate date,
        @NotNull LocalTime startTime) {}
