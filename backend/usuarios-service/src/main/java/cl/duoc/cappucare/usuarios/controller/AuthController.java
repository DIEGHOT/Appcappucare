package cl.duoc.cappucare.usuarios.controller;

import cl.duoc.cappucare.usuarios.dto.ActualizarPerfilRequest;
import cl.duoc.cappucare.usuarios.dto.EstadoResponse;
import cl.duoc.cappucare.usuarios.dto.LoginRequest;
import cl.duoc.cappucare.usuarios.dto.LoginResponse;
import cl.duoc.cappucare.usuarios.dto.RecuperarRequest;
import cl.duoc.cappucare.usuarios.dto.RecuperarResponse;
import cl.duoc.cappucare.usuarios.dto.RegistroRequest;
import cl.duoc.cappucare.usuarios.dto.RestablecerRequest;
import cl.duoc.cappucare.usuarios.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final String PREFIJO = "Bearer ";

    private final AuthService servicio;

    public AuthController(AuthService servicio) {
        this.servicio = servicio;
    }

    /** Lo usa la app para saber si el servidor está encendido antes de pedir las credenciales. */
    @GetMapping("/estado")
    public EstadoResponse estado() {
        return new EstadoResponse("usuarios-service", "ok");
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest datos) {
        return servicio.login(datos);
    }

    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public LoginResponse registro(@Valid @RequestBody RegistroRequest datos) {
        return servicio.registrar(datos);
    }

    @PostMapping("/recuperar")
    public RecuperarResponse recuperar(@Valid @RequestBody RecuperarRequest datos) {
        return servicio.solicitarRecuperacion(datos);
    }

    @PostMapping("/restablecer")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void restablecer(@Valid @RequestBody RestablecerRequest datos) {
        servicio.restablecer(datos);
    }

    @PutMapping("/perfil")
    public LoginResponse actualizarPerfil(@RequestHeader(value = "Authorization", required = false) String autorizacion,
                                          @Valid @RequestBody ActualizarPerfilRequest datos) {
        return servicio.actualizarPerfil(extraerToken(autorizacion), datos);
    }

    @GetMapping("/validar")
    public LoginResponse validar(@RequestHeader(value = "Authorization", required = false) String autorizacion) {
        return servicio.validar(extraerToken(autorizacion));
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@RequestHeader(value = "Authorization", required = false) String autorizacion) {
        servicio.logout(extraerToken(autorizacion));
    }

    private String extraerToken(String autorizacion) {
        return autorizacion != null && autorizacion.startsWith(PREFIJO)
                ? autorizacion.substring(PREFIJO.length()).trim()
                : null;
    }
}
