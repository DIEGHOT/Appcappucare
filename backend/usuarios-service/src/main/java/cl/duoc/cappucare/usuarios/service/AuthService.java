package cl.duoc.cappucare.usuarios.service;

import cl.duoc.cappucare.usuarios.dto.ActualizarPerfilRequest;
import cl.duoc.cappucare.usuarios.dto.LoginRequest;
import cl.duoc.cappucare.usuarios.dto.LoginResponse;
import cl.duoc.cappucare.usuarios.dto.RecuperarRequest;
import cl.duoc.cappucare.usuarios.dto.RecuperarResponse;
import cl.duoc.cappucare.usuarios.dto.RegistroRequest;
import cl.duoc.cappucare.usuarios.dto.RestablecerRequest;
import cl.duoc.cappucare.usuarios.exception.ConflictoException;
import cl.duoc.cappucare.usuarios.exception.CredencialesInvalidasException;
import cl.duoc.cappucare.usuarios.exception.NoEncontradoException;
import cl.duoc.cappucare.usuarios.exception.SolicitudInvalidaException;
import cl.duoc.cappucare.usuarios.model.Usuario;
import cl.duoc.cappucare.usuarios.repository.UsuarioRepository;
import java.security.SecureRandom;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    /** Los 4 roles de la aplicación (cada uno tiene privilegios distintos en la app móvil). */
    static final List<String> PERFILES = List.of("Administrador", "Bodeguero", "Vendedor", "Auditor");
    static final String PERFIL_REGISTRO = "Administrador";
    static final long VIGENCIA_CODIGO_MS = 10 * 60 * 1000L;
    static final String MENSAJE_INVALIDO = "Usuario o contraseña incorrectos";

    private final UsuarioRepository repositorio;
    private final PasswordEncoder codificador;

    /** Códigos de recuperación pendientes (correo -> código y hora de vencimiento). */
    private final Map<String, CodigoRecuperacion> codigos = new ConcurrentHashMap<>();
    private final SecureRandom aleatorio = new SecureRandom();

    private record CodigoRecuperacion(String codigo, long venceEn) {
    }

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
     * Crea una cuenta nueva y deja la sesión iniciada. El perfil es opcional (por defecto Administrador,
     * decisión del caso académico). Usuario, correo y RUT deben ser únicos.
     */
    public LoginResponse registrar(RegistroRequest datos) {
        String login = datos.usuario().trim().toLowerCase();
        String correo = datos.correo().trim().toLowerCase();
        String rut = normalizarRut(datos.rut());
        String perfil = (datos.perfil() == null || datos.perfil().isBlank()) ? PERFIL_REGISTRO : datos.perfil().trim();
        if (!PERFILES.contains(perfil)) {
            throw new SolicitudInvalidaException("El perfil debe ser uno de: " + String.join(", ", PERFILES));
        }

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
        nuevo.setPerfil(perfil);
        nuevo.setRut(rut);
        nuevo.setCorreo(correo);
        nuevo.setClaveHash(codificador.encode(datos.clave()));
        Usuario guardado = repositorio.save(nuevo);

        String token = UUID.randomUUID().toString();
        sesiones.put(token, guardado.getUsuario());
        return LoginResponse.desde(guardado, token);
    }

    /** Genera un código de 6 dígitos para restablecer la contraseña (vigente 10 minutos). */
    public RecuperarResponse solicitarRecuperacion(RecuperarRequest datos) {
        String correo = datos.correo().trim().toLowerCase();
        repositorio.findByCorreo(correo)
                .orElseThrow(() -> new NoEncontradoException("No existe una cuenta con ese correo"));
        String codigo = String.format("%06d", aleatorio.nextInt(1_000_000));
        codigos.put(correo, new CodigoRecuperacion(codigo, System.currentTimeMillis() + VIGENCIA_CODIGO_MS));
        return new RecuperarResponse("Código generado. Vence en 10 minutos.", codigo);
    }

    /** Cambia la contraseña si el código coincide y no venció; el código se usa una sola vez. */
    public void restablecer(RestablecerRequest datos) {
        String correo = datos.correo().trim().toLowerCase();
        CodigoRecuperacion pendiente = codigos.get(correo);
        if (pendiente == null || System.currentTimeMillis() > pendiente.venceEn()
                || !pendiente.codigo().equals(datos.codigo().trim())) {
            throw new SolicitudInvalidaException("El código es incorrecto o ya venció");
        }
        Usuario usuario = repositorio.findByCorreo(correo)
                .orElseThrow(() -> new NoEncontradoException("No existe una cuenta con ese correo"));
        usuario.setClaveHash(codificador.encode(datos.nuevaClave()));
        repositorio.save(usuario);
        codigos.remove(correo);
    }

    /** Modifica nombre y correo del dueño del token; si se envía claveNueva, exige la contraseña actual. */
    public LoginResponse actualizarPerfil(String token, ActualizarPerfilRequest datos) {
        String nombreUsuario = token == null ? null : sesiones.get(token);
        Usuario usuario = (nombreUsuario == null ? Optional.<Usuario>empty() : repositorio.findByUsuario(nombreUsuario))
                .orElseThrow(() -> new CredencialesInvalidasException("La sesión no es válida"));

        String correo = datos.correo().trim().toLowerCase();
        if (!correo.equals(usuario.getCorreo()) && repositorio.existsByCorreo(correo)) {
            throw new ConflictoException("Ya existe una cuenta con ese correo");
        }
        if (datos.claveNueva() != null && !datos.claveNueva().isBlank()) {
            if (datos.claveActual() == null || !codificador.matches(datos.claveActual(), usuario.getClaveHash())) {
                throw new SolicitudInvalidaException("La contraseña actual no es correcta");
            }
            usuario.setClaveHash(codificador.encode(datos.claveNueva()));
        }
        usuario.setNombre(datos.nombre().trim());
        usuario.setCorreo(correo);
        return LoginResponse.desde(repositorio.save(usuario), token);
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
