package jp.satoclinic.backend.appointment;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class AppointmentScheduleTest {
    private final AppointmentSchedule schedule =
            new AppointmentSchedule(new ObjectMapper(), "appointment-schedule-test.json");

    @Test
    void dateOverridesTakePriorityOverRegularWeekdaySettings() {
        assertThat(schedule.sessionsFor(LocalDate.parse("2030-01-02"))).isEmpty();
        assertThat(schedule.sessionsFor(LocalDate.parse("2030-01-03")))
                .containsExactly(new AppointmentSchedule.Session(java.time.LocalTime.of(10, 0),
                        java.time.LocalTime.of(10, 40)));
    }
}
