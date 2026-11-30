package jp.satoclinic.backend.appointment;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class AppointmentScheduleException extends RuntimeException {
    public AppointmentScheduleException() {
        super("選択した日時は予約できません。表示された空き枠から選択してください。");
    }
}
