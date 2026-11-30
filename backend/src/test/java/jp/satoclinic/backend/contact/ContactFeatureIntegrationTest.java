package jp.satoclinic.backend.contact;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.mockito.ArgumentCaptor;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:contact;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.sql.init.mode=always",
        "spring.security.user.name=contact-admin",
        "spring.security.user.password={noop}test-only-password"
})
@AutoConfigureMockMvc
class ContactFeatureIntegrationTest {
    @Autowired private MockMvc mvc;
    @MockitoBean private JavaMailSender mailSender;

    @Test
    void acceptsContactWithoutAuthenticationAndSendsOnlyToConfiguredRecipient() throws Exception {
        mvc.perform(post("/api/contact")
                        .header("Origin", "null")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"テスト利用者","email":"test@example.com","phone":"03-1234-5678","message":"テスト問い合わせ"}
                                """))
                .andExpect(status().isNoContent())
                .andExpect(header().string("Access-Control-Allow-Origin", "*"));

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send((SimpleMailMessage) captor.capture());
        SimpleMailMessage sent = captor.getValue();
        org.assertj.core.api.Assertions.assertThat(sent.getTo())
                .containsExactly("202608_aw_makito@x-ide.sakura.ne.jp");
        org.assertj.core.api.Assertions.assertThat(sent.getText()).contains("テスト問い合わせ");
    }

    @Test
    void rejectsInvalidFieldsWithoutSendingMail() throws Exception {
        mvc.perform(post("/api/contact")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":" ","email":"invalid","phone":"","message":" "}
                                """))
                .andExpect(status().isBadRequest());

        verify(mailSender, never()).send((SimpleMailMessage) any());
    }

    @Test
    void reportsMailpitFailureAsUnavailable() throws Exception {
        org.mockito.Mockito.doThrow(new MailSendException("Mailpit unavailable"))
                .when(mailSender).send((SimpleMailMessage) any());

        mvc.perform(post("/api/contact")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"テスト利用者","email":"test@example.com","phone":"","message":"テスト問い合わせ"}
                                """))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    void allowsJsonPreflightFromStaticPage() throws Exception {
        mvc.perform(options("/api/contact")
                        .header("Origin", "null")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "*"));
    }
}
