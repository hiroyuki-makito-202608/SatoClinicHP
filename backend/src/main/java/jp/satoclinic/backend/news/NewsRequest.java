package jp.satoclinic.backend.news;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record NewsRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 10000) String body,
        @NotNull LocalDate announcementDate,
        LocalDateTime updatedAt,
        Boolean published) {
}
