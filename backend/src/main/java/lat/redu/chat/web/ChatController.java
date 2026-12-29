package lat.redu.chat.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;
import lat.redu.chat.internal.Chats;
import lat.redu.chat.internal.Conversacion;
import lat.redu.chat.internal.ConversacionRepository;
import lat.redu.chat.internal.Mensaje;
import lat.redu.chat.internal.MensajeRepository;
import lat.redu.compartido.web.UsuarioActual;
import lat.redu.usuario.UsuarioResumen;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/chats")
@RequiredArgsConstructor
class ChatController {
    private final Chats chats;
    private final ConversacionRepository conversaciones;
    private final MensajeRepository mensajes;

    record MensajeVista(Long id, Long autorId, String contenido, Instant enviadoEn) {
        static MensajeVista de(Mensaje m) {
            return m == null ? null : new MensajeVista(m.getId(), m.getAutorId(), m.getContenido(), m.getEnviadoEn());
        }
    }

    record ChatVista(Long id, UsuarioResumen con, MensajeVista ultimoMensaje, long sinLeer, Instant creadaEn) {
        static ChatVista de(Conversacion c, Long yo, Mensaje ultimo, long sinLeer) {
            return new ChatVista(c.getId(), UsuarioResumen.de(c.otro(yo)), MensajeVista.de(ultimo), sinLeer, c.getCreadaEn());
        }

        Instant actividad() {
            return ultimoMensaje == null ? creadaEn : ultimoMensaje.enviadoEn();
        }
    }

    record NuevoChat(@NotNull(message = "Elige con quién quieres chatear.") Long usuarioId) {}

    record NuevoMensaje(@NotBlank(message = "Escribe un mensaje.") @Size(max = 2000, message = "Usa 2000 caracteres como máximo.") String contenido) {}

    @GetMapping
    @Transactional(readOnly = true)
    public List<ChatVista> listar(UsuarioActual yo) {
        var lista = conversaciones.de(yo.id());
        if (lista.isEmpty()) return List.of();
        var ultimos = mensajes.ultimos(lista.stream().map(Conversacion::getId).toList()).stream()
                .collect(Collectors.toMap(Mensaje::getConversacionId, Function.identity()));
        var sinLeer = mensajes.sinLeer(yo.id()).stream()
                .collect(Collectors.toMap(MensajeRepository.SinLeer::getConversacionId, MensajeRepository.SinLeer::getTotal));
        return lista.stream()
                .map(c -> ChatVista.de(c, yo.id(), ultimos.get(c.getId()), sinLeer.getOrDefault(c.getId(), 0L)))
                .sorted(Comparator.comparing(ChatVista::actividad).reversed()).toList();
    }

    @PostMapping
    @Transactional
    public ChatVista abrir(@Valid @RequestBody NuevoChat p, UsuarioActual yo) {
        return ChatVista.de(chats.abrir(yo.id(), p.usuarioId()), yo.id(), null, 0);
    }

    @GetMapping("/{id}/mensajes")
    List<MensajeVista> mensajes(@PathVariable Long id, @RequestParam(required = false) Long antesDe,
                                @RequestParam(defaultValue = "40") int limite, UsuarioActual yo) {
        return chats.mensajes(yo.id(), id, antesDe, limite).stream().map(MensajeVista::de).toList();
    }

    @PostMapping("/{id}/mensajes")
    @ResponseStatus(HttpStatus.CREATED)
    MensajeVista enviar(@PathVariable Long id, @Valid @RequestBody NuevoMensaje p, UsuarioActual yo) {
        return MensajeVista.de(chats.enviar(yo.id(), id, p.contenido()));
    }

    @PutMapping("/{id}/leido")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void marcarLeido(@PathVariable Long id, UsuarioActual yo) {
        chats.marcarLeido(yo.id(), id);
    }
}
