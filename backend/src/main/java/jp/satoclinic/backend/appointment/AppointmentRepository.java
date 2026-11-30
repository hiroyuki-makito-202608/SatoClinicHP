package jp.satoclinic.backend.appointment;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Repository
public class AppointmentRepository {
    private final JdbcTemplate jdbc;

    public AppointmentRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Set<LocalDateTime> findStartsBetween(LocalDateTime fromInclusive, LocalDateTime toExclusive) {
        return jdbc.query("SELECT starts_at FROM appointments WHERE starts_at >= ? AND starts_at < ?",
                        (rs, rowNum) -> rs.getObject("starts_at", LocalDateTime.class), fromInclusive, toExclusive)
                .stream().collect(Collectors.toSet());
    }

    public boolean existsAt(LocalDateTime start) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM appointments WHERE starts_at = ?", Integer.class, start);
        return count != null && count > 0;
    }

    public void insert(AppointmentRecord appointment) {
        jdbc.update("""
                        INSERT INTO appointments (booking_number, patient_name, phone, email, appointment_type, starts_at, created_at)
                        VALUES (?, ?, ?, ?, ?, ?, ?)
                        """,
                appointment.bookingNumber(), appointment.name(), appointment.phone(), appointment.email(),
                appointment.appointmentType().name(), appointment.startsAt(), appointment.createdAt());
    }

    public Optional<AppointmentRecord> findForPatient(String bookingNumber, String phone) {
        List<AppointmentRecord> rows = jdbc.query("""
                        SELECT booking_number, patient_name, phone, email, appointment_type, starts_at, created_at
                        FROM appointments WHERE booking_number = ? AND phone = ?
                        """, this::mapRow, bookingNumber, phone);
        return rows.stream().findFirst();
    }

    public int updateStart(String bookingNumber, String phone, LocalDateTime startsAt) {
        return jdbc.update("UPDATE appointments SET starts_at = ? WHERE booking_number = ? AND phone = ?",
                startsAt, bookingNumber, phone);
    }

    public int delete(String bookingNumber, String phone) {
        return jdbc.update("DELETE FROM appointments WHERE booking_number = ? AND phone = ?", bookingNumber, phone);
    }

    public List<AppointmentRecord> findAll() {
        return jdbc.query("""
                        SELECT booking_number, patient_name, phone, email, appointment_type, starts_at, created_at
                        FROM appointments ORDER BY starts_at, booking_number
                        """, this::mapRow);
    }

    private AppointmentRecord mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new AppointmentRecord(rs.getString("booking_number"), rs.getString("patient_name"),
                rs.getString("phone"), rs.getString("email"), AppointmentType.valueOf(rs.getString("appointment_type")),
                rs.getObject("starts_at", LocalDateTime.class),
                rs.getObject("created_at", LocalDateTime.class));
    }
}
