package jp.satoclinic.backend.appointment;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class AppointmentController {
    private final AppointmentService service;

    public AppointmentController(AppointmentService service) {
        this.service = service;
    }

    @GetMapping("/api/appointments/slots")
    public List<AppointmentDayAvailability> availability() {
        return service.availability();
    }

    @PostMapping("/api/appointments")
    @ResponseStatus(HttpStatus.CREATED)
    public AppointmentConfirmation create(@Valid @RequestBody AppointmentCreateRequest request) {
        return service.create(request);
    }

    @PostMapping("/api/appointments/manage/lookup")
    public AppointmentConfirmation lookup(@Valid @RequestBody AppointmentIdentityRequest request) {
        return service.lookup(request);
    }

    @PostMapping("/api/appointments/manage/change")
    public AppointmentConfirmation change(@Valid @RequestBody AppointmentChangeRequest request) {
        return service.change(request);
    }

    @PostMapping("/api/appointments/manage/cancel")
    public AppointmentConfirmation cancel(@Valid @RequestBody AppointmentIdentityRequest request) {
        return service.cancel(request);
    }

    @GetMapping("/api/admin/appointments")
    public List<AppointmentAdminItem> all() {
        return service.all();
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Void> invalidRequest() {
        return ResponseEntity.badRequest().build();
    }
}
