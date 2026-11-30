package jp.satoclinic.backend.news;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record NewsItem(
        long id,
        String title,
        String body,
        LocalDate announcementDate,
        LocalDateTime updatedAt,
        boolean published) {
}
