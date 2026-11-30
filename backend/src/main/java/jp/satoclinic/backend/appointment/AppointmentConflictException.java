package jp.satoclinic.backend.appointment;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class AppointmentConflictException extends RuntimeException {
    public AppointmentConflictException() {
        super("この予約枠はすでに埋まっています。別の枠を選択してください。");
    }
}
