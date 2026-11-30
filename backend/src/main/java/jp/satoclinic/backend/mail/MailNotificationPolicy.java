package jp.satoclinic.backend.mail;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class MailNotificationPolicy {
    private final boolean renderEnvironment;

    public MailNotificationPolicy(@Value("${RENDER:false}") boolean renderEnvironment) {
        this.renderEnvironment = renderEnvironment;
    }

    public boolean enabled() {
        return !renderEnvironment;
    }
}
