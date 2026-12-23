package inventory_manager.controller;

import inventory_manager.dto.DescripcionRequest;
import inventory_manager.model.Usuario;
import inventory_manager.service.DescripcionService;
import inventory_manager.service.LimiteUso;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.util.Map;

@RestController
@RequestMapping("/api/productos")
public class DescripcionController {

    private static final Logger log = LoggerFactory.getLogger(DescripcionController.class);
    private static final int MAX_NAME_LENGTH = 100;

    private final DescripcionService descripcionService;
    private final LimiteUso limite = new LimiteUso(10, 50, Clock.systemUTC());

    public DescripcionController(DescripcionService descripcionService) {
        this.descripcionService = descripcionService;
    }

    // Protected by SecurityConfig: only logged-in users reach this method.
    @PostMapping("/descripcion")
    public ResponseEntity<Map<String, String>> generar(
            @RequestBody DescripcionRequest request,
            @AuthenticationPrincipal Usuario usuario) {

        String nombre = request.nombre() == null ? "" : request.nombre().strip();
        if (nombre.isEmpty() || nombre.length() > MAX_NAME_LENGTH) {
            return error(HttpStatus.BAD_REQUEST, "Escribe un nombre de producto (máximo 100 caracteres)");
        }
        if (!descripcionService.isConfigured()) {
            return error(HttpStatus.SERVICE_UNAVAILABLE, "La función de IA no está configurada");
        }
        if (!limite.permitir(usuario.getEmail())) {
            return error(HttpStatus.TOO_MANY_REQUESTS, "Límite diario de la IA alcanzado. Inténtalo mañana");
        }

        try {
            return ResponseEntity.ok(Map.of("descripcion", descripcionService.generar(nombre)));
        } catch (RuntimeException e) {
            // Caught here on purpose: an unhandled error would reach the browser as 403 and log the user out.
            log.warn("Gemini call failed: {}", e.getMessage());
            return error(HttpStatus.BAD_GATEWAY, "No se pudo generar la descripción. Inténtalo de nuevo");
        }
    }

    private static ResponseEntity<Map<String, String>> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("error", message));
    }
}
