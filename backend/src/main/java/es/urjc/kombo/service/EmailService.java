package es.urjc.kombo.service;

import java.nio.charset.StandardCharsets;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import es.urjc.kombo.dto.UserDTO;
import es.urjc.kombo.model.User;

// Emails sent to the users (complementary technology, made with Spring Mail). The SMTP server is set in
// application.properties. The texts are in Spanish because the users read them.
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private static final String WELCOME_SUBJECT = "Te damos la bienvenida a Kombo";

    // What the user can do with the account
    private static final String CUSTOMER_TEXT =
            "Ya puedes guardar tus direcciones, consultar tus pedidos y repetir tus favoritos.";
    private static final String EMPLOYEE_TEXT =
            "Ya puedes iniciar sesión con este correo para gestionar los pedidos y consultar el inventario.";

    // The same email in plain text, for the email clients that do not show HTML. The first %s is the name of the user
    // and the second one the text of their role
    private static final String WELCOME_TEXT = """
            Hola, %s:

            Tu cuenta en Kombo se ha creado correctamente. ¡Gracias por unirte!

            %s

            El equipo de Kombo
            """;

    // Styles inside the elements, because many email clients ignore the style sheets
    private static final String WELCOME_HTML = """
            <!DOCTYPE html>
            <html lang="es">
            <body style="margin:0;padding:24px;background:#f6f3ef;font-family:Arial,sans-serif;color:#222222">
              <div style="max-width:480px;margin:0 auto;padding:32px;background:#ffffff;border-radius:12px">
                <p style="margin:0 0 24px;font-size:28px;font-weight:bold;color:#ea5d2f">Kombo</p>
                <h1 style="margin:0 0 16px;font-size:20px">Hola, %s:</h1>
                <p>Tu cuenta en Kombo se ha creado correctamente. ¡Gracias por unirte!</p>
                <p>%s</p>
                <p style="margin:24px 0 0">El equipo de Kombo</p>
              </div>
            </body>
            </html>
            """;

    private final JavaMailSender mailSender;
    private final String from;

    public EmailService(JavaMailSender mailSender, @Value("${kombo.mail.from}") String from) {
        this.mailSender = mailSender;
        this.from = from;
    }

    // Welcome email of a new account, created in the sign up or by the administrator (who gives the password to the
    // user: it is never sent by email). It is sent in another thread, so nobody waits for the SMTP server, and if it
    // fails the account is kept and the error is only written in the log.
    @Async
    public void sendWelcome(UserDTO user) {
        String roleText = user.role() == User.Role.EMPLOYEE ? EMPLOYEE_TEXT : CUSTOMER_TEXT;
        try {
            mailSender.send(message -> {
                MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
                helper.setFrom(from);
                helper.setTo(user.email());
                helper.setSubject(WELCOME_SUBJECT);
                // The name is written by the user: escaped, so it cannot add HTML to the email
                helper.setText(WELCOME_TEXT.formatted(user.name(), roleText),
                        WELCOME_HTML.formatted(HtmlUtils.htmlEscape(user.name(), StandardCharsets.UTF_8.name()),
                                roleText));
            });
        } catch (MailException e) {
            log.warn("The welcome email of user {} could not be sent", user.id(), e);
        }
    }
}
