package cl.duoc.cappucare.usuarios.service;

import cl.duoc.cappucare.usuarios.dto.LoginRequest;
import cl.duoc.cappucare.usuarios.dto.LoginResponse;
import cl.duoc.cappucare.usuarios.dto.RegistroRequest;
import cl.duoc.cappucare.usuarios.exception.ConflictoException;
import cl.duoc.cappucare.usuarios.exception.CredencialesInvalidasException;
import cl.duoc.cappucare.usuarios.model.Usuario;
import cl.duoc.cappucare.usuarios.repository.UsuarioRepository;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    static final String PERFIL_REGISTRO = "Administrador";
    static final String MENSAJE_INVALIDO = "Usuario o contraseña incorrectos";

    private final UsuarioRepository repositorio;
    private final PasswordEncoder codificador;

    /** Sesiones activas (token -> usuario). Se pierden al reiniciar el servicio: basta para el prototipo. */
    private final Map<String, String> sesiones = new ConcurrentHashMap<>();

    public AuthService(UsuarioRepository repositorio, PasswordEncoder codificador) {
        this.repositorio = repositorio;
        this.codificador = codificador;
    }

    /** Valida las credenciales; el mensaje de error no revela si falló el usuario o la contraseña. */
    public LoginResponse login(LoginRequest datos) {
        Usuario usuario = repositorio.findByUsuario(datos.usuario().trim().toLowerCase())
                .orElseThrow(() -> new CredencialesInvalidasException(MENSAJE_INVALIDO));
        if (!codificador.matches(datos.clave(), usuario.getClaveHash())) {
            throw new CredencialesInvalidasException(MENSAJE_INVALIDO);
        }
        String token = UUID.randomUUID().toString();
        sesiones.put(token, usuario.getUsuario());
        return LoginResponse.desde(usuario, token);
    }

    /**
     * Crea una cuenta nueva con perfil Administrador (decisión del caso académico) y deja la sesión iniciada.
     * Usuario, correo y RUT deben ser únicos.
     */
    public LoginResponse registrar(RegistroRequest datos) {
        String login = datos.usuario().trim().toLowerCase();
        String correo = datos.correo().trim().toLowerCase();
        String rut = normalizarRut(datos.rut());

        if (repositorio.existsByUsuario(login)) {
            throw new ConflictoException("El usuario «" + login + "» ya está en uso");
        }
        if (repositorio.existsByCorreo(correo)) {
            throw new ConflictoException("Ya existe una cuenta con ese correo");
        }
        if (repositorio.existsByRut(rut)) {
            throw new ConflictoException("Ya existe una cuenta con ese RUT");
        }

        Usuario nuevo = new Usuario();
        nuevo.setUsuario(login);
        nuevo.setNombre(datos.nombre().trim());
        nuevo.setPerfil(PERFIL_REGISTRO);
        nuevo.setRut(rut);
        nuevo.setCorreo(correo);
        nuevo.setClaveHash(codificador.encode(datos.clave()));
        Usuario guardado = repositorio.save(nuevo);

        String token = UUID.randomUUID().toString();
        sesiones.put(token, guardado.getUsuario());
        return LoginResponse.desde(guardado, token);
    }

    /** "12.345.678-k" -> "12345678-K". */
    static String normalizarRut(String rut) {
        return rut.trim().replace(".", "").toUpperCase();
    }

    /** Devuelve el usuario dueño del token, o lanza 401 si la sesión no existe o ya se cerró. */
    public LoginResponse validar(String token) {
        String nombreUsuario = token == null ? null : sesiones.get(token);
        Optional<Usuario> usuario = nombreUsuario == null ? Optional.empty() : repositorio.findByUsuario(nombreUsuario);
        return usuario.map(u -> LoginResponse.desde(u, token))
                .orElseThrow(() -> new CredencialesInvalidasException("La sesión no es válida"));
    }

    public void logout(String token) {
        if (token != null) {
            sesiones.remove(token);
        }
    }
}
