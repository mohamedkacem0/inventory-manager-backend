package inventory_manager.controller;

import inventory_manager.dto.*;
import inventory_manager.model.Usuario;
import inventory_manager.repository.UsuarioRepository;
import inventory_manager.security.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtil jwtUtil;

    @PostMapping("/register")
public ResponseEntity<?> register(@RequestBody RegisterRequest request) {
    if (isBlank(request.getNombre()) || isBlank(request.getEmail()) || isBlank(request.getPassword())) {
        return ResponseEntity.badRequest().body(java.util.Map.of("error", "Nombre, email y contraseña son obligatorios"));
    }

    // BCrypt no admite contraseñas de más de 72 bytes
    if (request.getPassword().getBytes(StandardCharsets.UTF_8).length > 72) {
        return ResponseEntity.badRequest().body(java.util.Map.of("error", "La contraseña es demasiado larga"));
    }

    if (usuarioRepository.findByEmail(request.getEmail()).isPresent()) {
        return ResponseEntity.badRequest().body(java.util.Map.of("error", "Ese email ya está registrado"));
    }

    Usuario usuario = new Usuario();
    usuario.setNombre(request.getNombre());
    usuario.setEmail(request.getEmail());
    usuario.setPassword(passwordEncoder.encode(request.getPassword()));
    usuario.setRol("USER");

    usuarioRepository.save(usuario);

    return ResponseEntity.status(201).body(java.util.Map.of("message", "Usuario creado correctamente"));
}

    @PostMapping("/login")
public ResponseEntity<?> login(@RequestBody LoginRequest request) {
    if (isBlank(request.getEmail()) || isBlank(request.getPassword())) {
        return ResponseEntity.badRequest().body(java.util.Map.of("error", "Email y contraseña son obligatorios"));
    }

    var usuarioOpt = usuarioRepository.findByEmail(request.getEmail());

    if (usuarioOpt.isEmpty()) {
        return ResponseEntity.badRequest().body(java.util.Map.of("error", "Credenciales incorrectas"));
    }

    Usuario usuario = usuarioOpt.get();

    if (!passwordEncoder.matches(request.getPassword(), usuario.getPassword())) {
        return ResponseEntity.badRequest().body(java.util.Map.of("error", "Credenciales incorrectas"));
    }

    String token = jwtUtil.generateToken(usuario.getEmail(), usuario.getRol());

    return ResponseEntity.ok(
        new AuthResponse(token, usuario.getNombre(), usuario.getEmail(), usuario.getRol())
    );
}

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
