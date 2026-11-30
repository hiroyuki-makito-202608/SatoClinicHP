package jp.satoclinic.backend.contact;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
public class ContactDeliveryException extends RuntimeException {
    public ContactDeliveryException(Throwable cause) {
        super(cause);
    }
}
