package jp.satoclinic.backend.appointment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AppointmentIdentityRequest(
        @NotBlank @Pattern(regexp = "[A-F0-9]{12}") String bookingNumber,
        @NotBlank @Size(max = 30) String phone) {}
