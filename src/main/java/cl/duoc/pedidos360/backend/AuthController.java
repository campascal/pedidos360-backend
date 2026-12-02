
package cl.duoc.pedidos360.backend;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthController(
        UsuarioRepository usuarioRepository,
        PasswordEncoder passwordEncoder,
        JwtService jwtService) {
    this.usuarioRepository = usuarioRepository;
    this.passwordEncoder = passwordEncoder;
    this.jwtService = jwtService;
    }

    public record RegistroRequest(
            String nombre,
            String correo,
            String password) {
    }

    @PostMapping("/registro")
    public ResponseEntity<?> registrar(
            @RequestBody RegistroRequest request) {

        if (request == null
                || request.nombre() == null
                || request.nombre().isBlank()
                || request.correo() == null
                || request.correo().isBlank()
                || request.password() == null
                || request.password().length() < 8) {

            return ResponseEntity.badRequest()
                    .body(Map.of("mensaje", "Datos inválidos. La contraseña debe tener al menos 8 caracteres."));
        }

        String correo = request.correo().trim().toLowerCase();

        if (usuarioRepository.existsByCorreo(correo)) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("mensaje", "El correo ya está registrado."));
        }

        Usuario usuario = new Usuario();
        usuario.setNombre(request.nombre().trim());
        usuario.setCorreo(correo);
        usuario.setPasswordHash(passwordEncoder.encode(request.password()));
        usuario.setRol("USUARIO");

        usuarioRepository.save(usuario);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("mensaje", "Usuario registrado correctamente."));
    }
    public record LoginRequest(
        String correo,
        String password) {
}

@PostMapping("/login")
public ResponseEntity<?> login(@RequestBody LoginRequest request) {

    if (request == null
            || request.correo() == null
            || request.correo().isBlank()
            || request.password() == null
            || request.password().isBlank()) {

        return ResponseEntity.badRequest()
                .body(Map.of("mensaje", "Debe ingresar correo y contraseña."));
    }

    String correo = request.correo().trim().toLowerCase();

    return usuarioRepository.findByCorreo(correo)
            .filter(usuario -> passwordEncoder.matches(
                    request.password(),
                    usuario.getPasswordHash()
            ))
            .<ResponseEntity<?>>map(usuario ->
        ResponseEntity.ok(Map.of(
                "mensaje", "Inicio de sesión correcto.",
                "nombre", usuario.getNombre(),
                "rol", usuario.getRol(),
                "token", jwtService.generarToken(usuario)
        ))
)
            .orElseGet(() ->
                    ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                            .body(Map.of("mensaje", "Correo o contraseña incorrectos."))
            );
}
}
