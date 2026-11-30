package jp.satoclinic.backend.appointment;

import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import jp.satoclinic.backend.mail.MailNotificationPolicy;

@Service
public class AppointmentNotificationService {
    private static final String RECIPIENT = "202608_aw_makito@x-ide.sakura.ne.jp";

    private final JavaMailSender mailSender;
    private final MailNotificationPolicy mailPolicy;

    public AppointmentNotificationService(JavaMailSender mailSender, MailNotificationPolicy mailPolicy) {
        this.mailSender = mailSender;
        this.mailPolicy = mailPolicy;
    }

    public boolean send(String event, AppointmentRecord appointment, String previousSlot) {
        if (!mailPolicy.enabled()) return false;
        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setTo(RECIPIENT);
        mail.setSubject("佐藤医院 予約通知（" + event + "）");
        StringBuilder body = new StringBuilder()
                .append("予約番号: ").append(appointment.bookingNumber()).append('\n')
                .append("氏名: ").append(appointment.name()).append('\n')
                .append("電話番号: ").append(appointment.phone()).append('\n')
                .append("診療内容: ").append(appointment.appointmentType().label()).append('\n')
                .append("メールアドレス: ").append(appointment.email() == null ? "未入力" : appointment.email()).append('\n');
        if (previousSlot != null) body.append("変更前: ").append(previousSlot).append('\n');
        body.append("日時: ").append(appointment.startsAt().toLocalDate()).append(' ')
                .append(appointment.startsAt().toLocalTime()).append("～")
                .append(appointment.startsAt().toLocalTime().plusMinutes(20)).append('\n');
        mail.setText(body.toString());
        try {
            mailSender.send(mail);
            return true;
        } catch (MailException exception) {
            return false;
        }
    }

    public boolean mailNotificationsEnabled() {
        return mailPolicy.enabled();
    }
}
