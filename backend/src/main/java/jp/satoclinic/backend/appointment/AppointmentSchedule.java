package jp.satoclinic.backend.appointment;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Component
public class AppointmentSchedule {
    private static final Set<String> WEEKDAY_KEYS = Set.of(
            "monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday");

    private final ScheduleDefinition definition;

    public AppointmentSchedule(ObjectMapper objectMapper,
                               @Value("${clinic.schedule.resource:appointment-schedule.json}") String resourceName) {
        try (var input = new ClassPathResource(resourceName).getInputStream()) {
            this.definition = objectMapper.readValue(input, ScheduleDefinition.class);
            validateDefinition();
        } catch (IOException | RuntimeException exception) {
            throw new IllegalStateException("Could not load appointment schedule resource: " + resourceName, exception);
        }
    }

    public List<Session> sessionsFor(LocalDate date) {
        DateOverride override = definition.dateOverrides().get(date.toString());
        if (override != null) {
            return override.closed() ? List.of() : override.sessions();
        }
        String key = date.getDayOfWeek().name().toLowerCase(Locale.ROOT);
        return definition.weekdays().getOrDefault(key, List.of());
    }

    private void validateDefinition() {
        if (definition == null) {
            throw new IllegalArgumentException("The schedule definition must not be empty.");
        }
        if (definition.weekdays() == null || definition.dateOverrides() == null) {
            throw new IllegalArgumentException("Both weekdays and dateOverrides are required.");
        }
        if (!definition.weekdays().keySet().equals(WEEKDAY_KEYS)) {
            throw new IllegalArgumentException("weekdays must define exactly monday through sunday.");
        }
        for (Map.Entry<String, List<Session>> entry : definition.weekdays().entrySet()) {
            if (entry.getValue() == null) {
                throw new IllegalArgumentException("Weekday sessions must be an array; use [] for a closed day.");
            }
            validateSessions(entry.getValue());
        }
        for (Map.Entry<String, DateOverride> entry : definition.dateOverrides().entrySet()) {
            if (entry.getKey() == null) {
                throw new IllegalArgumentException("Date override keys must use YYYY-MM-DD format.");
            }
            try {
                if (!LocalDate.parse(entry.getKey()).toString().equals(entry.getKey())) {
                    throw new IllegalArgumentException("Date override keys must use YYYY-MM-DD format.");
                }
            } catch (java.time.DateTimeException exception) {
                throw new IllegalArgumentException("Invalid date override key: " + entry.getKey(), exception);
            }
            DateOverride override = entry.getValue();
            if (override == null) {
                throw new IllegalArgumentException("Date overrides must define a closed flag and sessions.");
            }
            if (override.sessions() != null) validateSessions(override.sessions());
            if (override.closed() && override.sessions() != null && !override.sessions().isEmpty()) {
                throw new IllegalArgumentException("A closed date override must not define open sessions.");
            }
            if (!override.closed() && (override.sessions() == null || override.sessions().isEmpty())) {
                throw new IllegalArgumentException("An open date override must define at least one session.");
            }
        }
    }

    private void validateSessions(List<Session> sessions) {
        LocalTime previousEnd = null;
        for (Session session : sessions) {
            if (session == null || session.start() == null || session.end() == null
                    || !session.start().isBefore(session.end())) {
                throw new IllegalArgumentException("Each session must have a start before its end.");
            }
            if (previousEnd != null && session.start().isBefore(previousEnd)) {
                throw new IllegalArgumentException("Sessions must not overlap and must be ordered.");
            }
            if (session.start().getSecond() != 0 || session.start().getNano() != 0
                    || session.end().getSecond() != 0 || session.end().getNano() != 0) {
                throw new IllegalArgumentException("Session times must use whole minutes.");
            }
            if (session.start().getMinute() % 20 != 0 || session.end().getMinute() % 20 != 0
                    || Duration.between(session.start(), session.end()).toMinutes() % 20 != 0) {
                throw new IllegalArgumentException("Session boundaries and durations must align to 20-minute slots.");
            }
            previousEnd = session.end();
        }
    }

    public record Session(LocalTime start, LocalTime end) {}

    public record DateOverride(boolean closed, List<Session> sessions) {}

    public record ScheduleDefinition(Map<String, List<Session>> weekdays,
                                     Map<String, DateOverride> dateOverrides) {}
}
