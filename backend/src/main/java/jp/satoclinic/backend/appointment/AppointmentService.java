package jp.satoclinic.backend.appointment;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class AppointmentService {
    private static final int SLOT_MINUTES = 20;

    private final AppointmentRepository repository;
    private final AppointmentSchedule schedule;
    private final AppointmentNotificationService notifications;
    private final Clock clock;

    public AppointmentService(AppointmentRepository repository, AppointmentSchedule schedule,
                              AppointmentNotificationService notifications, Clock appointmentClock) {
        this.repository = repository;
        this.schedule = schedule;
        this.notifications = notifications;
        this.clock = appointmentClock;
    }

    public List<AppointmentDayAvailability> availability() {
        LocalDate tomorrow = LocalDate.now(clock).plusDays(1);
        LocalDate lastDate = LocalDate.now(clock).plusDays(7);
        var booked = repository.findStartsBetween(tomorrow.atStartOfDay(), lastDate.plusDays(1).atStartOfDay());
        List<AppointmentDayAvailability> days = new ArrayList<>();
        for (LocalDate date = tomorrow; !date.isAfter(lastDate); date = date.plusDays(1)) {
            List<AppointmentDayAvailability.Slot> slots = new ArrayList<>();
            for (AppointmentSchedule.Session session : schedule.sessionsFor(date)) {
                for (LocalTime time = session.start(); !time.plusMinutes(SLOT_MINUTES).isAfter(session.end());
                     time = time.plusMinutes(SLOT_MINUTES)) {
                    boolean available = !booked.contains(LocalDateTime.of(date, time));
                    slots.add(new AppointmentDayAvailability.Slot(time, time.plusMinutes(SLOT_MINUTES), available));
                }
            }
            days.add(new AppointmentDayAvailability(date, List.copyOf(slots)));
        }
        return List.copyOf(days);
    }

    public AppointmentConfirmation create(AppointmentCreateRequest request) {
        LocalDateTime startsAt = validateSlot(request.date(), request.startTime());
        String bookingNumber = UUID.randomUUID().toString().replace("-", "")
                .substring(0, 12).toUpperCase(Locale.ROOT);
        AppointmentRecord appointment = new AppointmentRecord(bookingNumber, request.name().trim(),
                request.phone().trim(), blankToNull(request.email()), request.appointmentType(), startsAt, LocalDateTime.now(clock));
        try {
            repository.insert(appointment);
        } catch (DuplicateKeyException exception) {
            throw new AppointmentConflictException();
        }
        boolean notified = notifications.send("新規予約", appointment, null);
        return AppointmentConfirmation.from(appointment, notified, notifications.mailNotificationsEnabled());
    }

    public AppointmentConfirmation lookup(AppointmentIdentityRequest request) {
        return AppointmentConfirmation.from(find(request.bookingNumber(), request.phone()), null,
                notifications.mailNotificationsEnabled());
    }

    public AppointmentConfirmation change(AppointmentChangeRequest request) {
        AppointmentRecord previous = find(request.bookingNumber(), request.phone());
        LocalDateTime startsAt = validateSlot(request.date(), request.startTime());
        try {
            int updated = repository.updateStart(request.bookingNumber(), request.phone(), startsAt);
            if (updated == 0) throw new AppointmentNotFoundException();
        } catch (DuplicateKeyException exception) {
            throw new AppointmentConflictException();
        }
        AppointmentRecord changed = new AppointmentRecord(previous.bookingNumber(), previous.name(), previous.phone(),
                previous.email(), previous.appointmentType(), startsAt, previous.createdAt());
        String previousSlot = previous.startsAt().toLocalDate() + " " + previous.startsAt().toLocalTime();
        boolean notified = notifications.send("予約変更", changed, previousSlot);
        return AppointmentConfirmation.from(changed, notified, notifications.mailNotificationsEnabled());
    }

    public AppointmentConfirmation cancel(AppointmentIdentityRequest request) {
        AppointmentRecord appointment = find(request.bookingNumber(), request.phone());
        if (repository.delete(request.bookingNumber(), request.phone()) == 0) throw new AppointmentNotFoundException();
        boolean notified = notifications.send("予約キャンセル", appointment, null);
        return AppointmentConfirmation.from(appointment, notified, notifications.mailNotificationsEnabled());
    }

    public List<AppointmentAdminItem> all() {
        return repository.findAll().stream().map(AppointmentAdminItem::from).toList();
    }

    private AppointmentRecord find(String bookingNumber, String phone) {
        return repository.findForPatient(bookingNumber, phone.trim()).orElseThrow(AppointmentNotFoundException::new);
    }

    private LocalDateTime validateSlot(LocalDate date, LocalTime startTime) {
        LocalDate today = LocalDate.now(clock);
        if (date.isBefore(today.plusDays(1)) || date.isAfter(today.plusDays(7))) {
            throw new AppointmentScheduleException();
        }
        boolean valid = schedule.sessionsFor(date).stream().anyMatch(session ->
                !startTime.isBefore(session.start())
                        && !startTime.plusMinutes(SLOT_MINUTES).isAfter(session.end())
                        && session.start().until(startTime, java.time.temporal.ChronoUnit.MINUTES) % SLOT_MINUTES == 0);
        if (!valid) throw new AppointmentScheduleException();
        return LocalDateTime.of(date, startTime);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
