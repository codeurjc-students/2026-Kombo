package es.urjc.kombo.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessagePreparator;

import es.urjc.kombo.dto.UserDTO;
import es.urjc.kombo.model.User;
import jakarta.mail.Message;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;

// Content of the welcome email, with the SMTP server mocked
class EmailServiceTest {

    private final JavaMailSender mailSender = mock(JavaMailSender.class);
    private final EmailService emailService = new EmailService(mailSender, "Kombo <no-reply@kombo.com>");

    @Test
    void theWelcomeEmailIsSentToTheCustomerWithTheirName() throws Exception {
        MimeMessage message = welcomeEmailOf(User.Role.CUSTOMER, "Lucía");

        assertThat(message.getSubject()).isEqualTo("Te damos la bienvenida a Kombo");
        assertThat(message.getFrom()[0]).hasToString("Kombo <no-reply@kombo.com>");
        assertThat(message.getRecipients(Message.RecipientType.TO)[0]).hasToString("lucia@example.com");
        assertThat(textOf(message, "text/plain")).contains("Hola, Lucía:", "Tu cuenta en Kombo se ha creado");
        assertThat(textOf(message, "text/html")).contains("Hola, Lucía:", "Tu cuenta en Kombo se ha creado");
    }

    @Test
    void aCustomerReadsWhatTheyCanDoWithTheAccount() throws Exception {
        assertThat(textOf(welcomeEmailOf(User.Role.CUSTOMER, "Ana"), "text/html")).contains("guardar tus direcciones");
    }

    @Test
    void anEmployeeReadsWhatTheyCanDoInTheRestaurant() throws Exception {
        MimeMessage message = welcomeEmailOf(User.Role.EMPLOYEE, "Luis");

        assertThat(textOf(message, "text/plain")).contains("gestionar los pedidos");
        assertThat(textOf(message, "text/html")).contains("gestionar los pedidos")
                .doesNotContain("guardar tus direcciones");
    }

    @Test
    void theNameCannotAddHtmlToTheEmail() throws Exception {
        MimeMessage message = welcomeEmailOf(User.Role.CUSTOMER, "<b>Ana</b>");

        assertThat(textOf(message, "text/html")).contains("&lt;b&gt;Ana&lt;/b&gt;").doesNotContain("<b>Ana</b>");
    }

    @Test
    void anErrorOfTheEmailServerDoesNotReachTheSignUp() {
        doThrow(new MailSendException("SMTP server not available")).when(mailSender)
                .send(any(MimeMessagePreparator.class));

        UserDTO customer = user(User.Role.CUSTOMER, "Ana");
        assertThatCode(() -> emailService.sendWelcome(customer)).doesNotThrowAnyException();
    }

    private MimeMessage welcomeEmailOf(User.Role role, String name) throws Exception {
        emailService.sendWelcome(user(role, name));

        ArgumentCaptor<MimeMessagePreparator> preparator = ArgumentCaptor.forClass(MimeMessagePreparator.class);
        verify(mailSender).send(preparator.capture());
        MimeMessage message = new MimeMessage((Session) null);
        preparator.getValue().prepare(message);
        message.saveChanges();
        return message;
    }

    // The text of the first part of the email with that type (the parts can be inside other parts)
    private static String textOf(Part part, String type) throws Exception {
        if (part.isMimeType(type)) {
            return (String) part.getContent();
        }
        if (part.getContent() instanceof Multipart parts) {
            for (int i = 0; i < parts.getCount(); i++) {
                String text = textOf(parts.getBodyPart(i), type);
                if (text != null) {
                    return text;
                }
            }
        }
        return null;
    }

    private static UserDTO user(User.Role role, String name) {
        return new UserDTO(2L, name, null, "lucia@example.com", null, role, List.of(), null);
    }
}
