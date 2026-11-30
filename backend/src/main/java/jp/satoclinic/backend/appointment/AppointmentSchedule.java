package jp.satoclinic.backend.appointment;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
public class AppointmentSchedule {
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
        if (definition.weekdays() == null || definition.dateOverrides() == null) {
            throw new IllegalArgumentException("Both weekdays and dateOverrides are required.");
        }
        for (List<Session> sessions : definition.weekdays().values()) validateSessions(sessions);
        for (DateOverride override : definition.dateOverrides().values()) {
            if (override.sessions() != null) validateSessions(override.sessions());
            if (!override.closed() && override.sessions() == null) {
                throw new IllegalArgumentException("An open date override must define sessions.");
            }
        }
    }

    private void validateSessions(List<Session> sessions) {
        LocalTime previousEnd = null;
        for (Session session : sessions) {
            if (session.start() == null || session.end() == null || !session.start().isBefore(session.end())) {
                throw new IllegalArgumentException("Each session must have a start before its end.");
            }
            if (previousEnd != null && session.start().isBefore(previousEnd)) {
                throw new IllegalArgumentException("Sessions must not overlap and must be ordered.");
            }
            if (session.start().getSecond() != 0 || session.start().getNano() != 0
                    || session.end().getSecond() != 0 || session.end().getNano() != 0) {
                throw new IllegalArgumentException("Session times must use whole minutes.");
            }
            previousEnd = session.end();
        }
    }

    public record Session(LocalTime start, LocalTime end) {}

    public record DateOverride(boolean closed, List<Session> sessions) {}

    public record ScheduleDefinition(Map<String, List<Session>> weekdays,
                                     Map<String, DateOverride> dateOverrides) {}
}
