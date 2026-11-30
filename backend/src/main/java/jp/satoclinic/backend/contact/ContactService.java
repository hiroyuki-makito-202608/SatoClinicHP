package jp.satoclinic.backend.contact;

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import jp.satoclinic.backend.mail.MailNotificationPolicy;

@Service
public class ContactService {
    private static final String RECIPIENT = "202608_aw_makito@x-ide.sakura.ne.jp";

    private final JavaMailSender mailSender;
    private final MailNotificationPolicy mailPolicy;

    public ContactService(JavaMailSender mailSender, MailNotificationPolicy mailPolicy) {
        this.mailSender = mailSender;
        this.mailPolicy = mailPolicy;
    }

    public boolean send(ContactRequest request) {
        if (!mailPolicy.enabled()) return false;
        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setTo(RECIPIENT);
        mail.setSubject("佐藤医院 お問い合わせ");
        mail.setText("氏名: " + request.name()
                + "\nメールアドレス: " + request.email()
                + "\n電話番号: " + (request.phone() == null || request.phone().isBlank() ? "未入力" : request.phone())
                + "\n\nお問い合わせ内容:\n" + request.message());
        try {
            mailSender.send(mail);
            return true;
        } catch (MailException exception) {
            throw new ContactDeliveryException(exception);
        }
    }

    public boolean mailNotificationsEnabled() {
        return mailPolicy.enabled();
    }
}
