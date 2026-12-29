package lat.redu.imagenes.web;

import java.time.Duration;
import java.util.UUID;
import lat.redu.compartido.errores.ReduException;
import lat.redu.imagenes.internal.ImagenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/imagenes")
@RequiredArgsConstructor
class ImagenController {
    private final ImagenRepository repositorio;

    @GetMapping("/{id}")
    ResponseEntity<byte[]> ver(@PathVariable UUID id) {
        var imagen = repositorio.findById(id).orElseThrow(() -> ReduException.noEncontrado("La imagen no existe."));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(imagen.getTipo()))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable())
                .body(imagen.getDatos());
    }
}
