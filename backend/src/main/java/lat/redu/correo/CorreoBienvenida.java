package lat.redu.correo;

import lat.redu.usuario.UsuarioRegistrado;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/** Avisa del registro sin retrasarlo: si el correo falla o no está configurado, la cuenta queda creada igual. */
@Slf4j
@Component
@RequiredArgsConstructor
class CorreoBienvenida {
    private final ObjectProvider<JavaMailSender> correo;
    @Value("${spring.mail.username:}")
    private String remitente;

    @Async
    @TransactionalEventListener
    void alRegistrarse(UsuarioRegistrado evento) {
        var enviador = correo.getIfAvailable();
        if (enviador == null || remitente.isBlank()) {
            log.debug("Correo sin configurar: no se envía la bienvenida.");
            return;
        }
        var mensaje = new SimpleMailMessage();
        mensaje.setFrom(remitente);
        mensaje.setTo(evento.email());
        mensaje.setSubject("Te damos la bienvenida a RedU, " + evento.username());
        mensaje.setText("""
                Tu cuenta de RedU está lista.

                Si no la creaste tú, responde a este correo y la desactivaremos.

                El equipo de RedU
                """);
        try {
            enviador.send(mensaje);
        } catch (MailException e) {
            log.warn("No se pudo enviar el correo de bienvenida al usuario {}", evento.id(), e);
        }
    }
}
