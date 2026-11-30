package jp.satoclinic.backend.appointment;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class AppointmentNotFoundException extends RuntimeException {
    public AppointmentNotFoundException() {
        super("予約が見つかりません。予約番号と電話番号を確認してください。");
    }
}
