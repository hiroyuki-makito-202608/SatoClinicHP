package jp.satoclinic.backend.appointment;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.mockito.ArgumentCaptor;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:appointments;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.sql.init.mode=always",
        "spring.security.user.name=appointment-admin",
        "spring.security.user.password={noop}test-only-password",
        "clinic.schedule.resource=appointment-schedule-test.json"
})
@AutoConfigureMockMvc
class AppointmentFeatureIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private ObjectMapper objectMapper;
    @MockitoBean private JavaMailSender mailSender;

    @BeforeEach
    void clearAppointments() {
        jdbc.update("DELETE FROM appointments");
    }

    @Test
    void availabilityBookingLookupChangeCancelAndNotificationsWork() throws Exception {
        mvc.perform(get("/api/appointments/slots").header("Origin", "null"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "*"));
        List<AppointmentDayAvailability> days = objectMapper.readValue(
                mvc.perform(get("/api/appointments/slots")).andReturn().getResponse().getContentAsString(),
                new TypeReference<>() {});
        LocalDate tomorrow = LocalDate.now(ZoneId.of("Asia/Tokyo")).plusDays(1);
        assertThat(days).hasSize(7);
        assertThat(days.getFirst().date()).isEqualTo(tomorrow);
        assertThat(days.getLast().date()).isEqualTo(tomorrow.plusDays(6));
        assertThat(days.getFirst().slots()).hasSize(3);

        AppointmentDayAvailability day = days.stream().filter(item -> !item.slots().isEmpty()).findFirst().orElseThrow();
        LocalTime firstTime = day.slots().getFirst().startTime();
        String createBody = """
                {"name":"予約テスト","phone":"000-1111-2222","email":"test@example.invalid","date":"%s","startTime":"%s"}
                """.formatted(day.date(), firstTime);
        mvc.perform(post("/api/appointments").contentType(MediaType.APPLICATION_JSON).content(createBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bookingNumber").isNotEmpty())
                .andExpect(jsonPath("$.notificationSent").value(true));

        List<AppointmentAdminItem> adminItems = objectMapper.readValue(
                mvc.perform(get("/api/admin/appointments").with(httpBasic("appointment-admin", "test-only-password")))
                        .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(), new TypeReference<>() {});
        assertThat(adminItems).hasSize(1);
        String bookingNumber = adminItems.getFirst().bookingNumber();

        mvc.perform(post("/api/appointments").contentType(MediaType.APPLICATION_JSON).content(createBody))
                .andExpect(status().isConflict());
        String identity = """
                {"bookingNumber":"%s","phone":"000-1111-2222"}
                """.formatted(bookingNumber);
        String wrongPhone = """
                {"bookingNumber":"%s","phone":"000-9999-9999"}
                """.formatted(bookingNumber);
        mvc.perform(post("/api/appointments/manage/lookup").contentType(MediaType.APPLICATION_JSON).content(wrongPhone))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/appointments/manage/lookup").contentType(MediaType.APPLICATION_JSON).content(identity))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookingNumber").value(bookingNumber));

        LocalTime secondTime = day.slots().stream().map(AppointmentDayAvailability.Slot::startTime)
                .filter(time -> !time.equals(firstTime)).findFirst().orElseThrow();
        String changeBody = """
                {"bookingNumber":"%s","phone":"000-1111-2222","date":"%s","startTime":"%s"}
                """.formatted(bookingNumber, day.date(), secondTime);
        mvc.perform(post("/api/appointments/manage/change").contentType(MediaType.APPLICATION_JSON).content(changeBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startTime").value(secondTime + ":00"))
                .andExpect(jsonPath("$.notificationSent").value(true));

        mvc.perform(post("/api/appointments/manage/cancel").contentType(MediaType.APPLICATION_JSON).content(identity))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.notificationSent").value(true));
        mvc.perform(post("/api/appointments/manage/lookup").contentType(MediaType.APPLICATION_JSON).content(identity))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/admin/appointments")).andExpect(status().isUnauthorized());
        ArgumentCaptor<SimpleMailMessage> mailCaptor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, org.mockito.Mockito.times(3)).send((SimpleMailMessage) mailCaptor.capture());
        assertThat(mailCaptor.getAllValues()).allSatisfy(mail ->
                assertThat(mail.getTo()).containsExactly("202608_aw_makito@x-ide.sakura.ne.jp"));
    }

    @Test
    void rejectsInvalidDatesTimesAndRequiredFields() throws Exception {
        mvc.perform(post("/api/appointments").contentType(MediaType.APPLICATION_JSON).content("""
                        {"name":"","phone":"","email":"bad","date":"2026-11-30","startTime":"08:00"}
                        """))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/appointments").contentType(MediaType.APPLICATION_JSON).content("""
                        {"name":"test","phone":"000","date":"2026-12-30","startTime":"08:00"}
                        """))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/appointments").contentType(MediaType.APPLICATION_JSON).content("""
                        {"name":"test","phone":"000","date":"%s","startTime":"09:00"}
                        """.formatted(LocalDate.now(ZoneId.of("Asia/Tokyo")).plusDays(1))))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/admin/appointments.html")).andExpect(status().isUnauthorized());
        verify(mailSender, never()).send((SimpleMailMessage) any());
    }
}
