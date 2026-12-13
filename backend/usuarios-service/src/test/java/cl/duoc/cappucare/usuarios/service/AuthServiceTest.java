package cl.duoc.cappucare.usuarios.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.duoc.cappucare.usuarios.dto.ActualizarPerfilRequest;
import cl.duoc.cappucare.usuarios.dto.LoginRequest;
import cl.duoc.cappucare.usuarios.dto.LoginResponse;
import cl.duoc.cappucare.usuarios.dto.RecuperarRequest;
import cl.duoc.cappucare.usuarios.dto.RegistroRequest;
import cl.duoc.cappucare.usuarios.dto.RestablecerRequest;
import cl.duoc.cappucare.usuarios.exception.ConflictoException;
import cl.duoc.cappucare.usuarios.exception.CredencialesInvalidasException;
import cl.duoc.cappucare.usuarios.exception.NoEncontradoException;
import cl.duoc.cappucare.usuarios.exception.SolicitudInvalidaException;
import cl.duoc.cappucare.usuarios.model.Usuario;
import cl.duoc.cappucare.usuarios.repository.UsuarioRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UsuarioRepository repositorio;

    private final PasswordEncoder codificador = new BCryptPasswordEncoder();
    private AuthService servicio;
    private Usuario ventas;

    @BeforeEach
    void preparar() {
        servicio = new AuthService(repositorio, codificador);
        ventas = new Usuario();
        ventas.setUsuario("ventas");
        ventas.setNombre("Vendedor Cappucare");
        ventas.setPerfil("Vendedor");
        ventas.setCorreo("ventas@cappucare.cl");
        ventas.setClaveHash(codificador.encode("ventas123"));
    }

    @Test
    void login_conCredencialesCorrectas_devuelveElPerfilYUnToken() {
        when(repositorio.findByUsuario("ventas")).thenReturn(Optional.of(ventas));

        LoginResponse respuesta = servicio.login(new LoginRequest("ventas", "ventas123"));

        assertEquals("Vendedor", respuesta.perfil());
        assertEquals("Vendedor Cappucare", respuesta.nombre());
        assertNotNull(respuesta.token());
    }

    @Test
    void login_ignoraMayusculasYEspaciosDelUsuario() {
        when(repositorio.findByUsuario("ventas")).thenReturn(Optional.of(ventas));

        LoginResponse respuesta = servicio.login(new LoginRequest("  VENTAS ", "ventas123"));

        assertEquals("ventas", respuesta.usuario());
    }

    @Test
    void login_conClaveIncorrecta_lanzaCredencialesInvalidas() {
        when(repositorio.findByUsuario("ventas")).thenReturn(Optional.of(ventas));

        CredencialesInvalidasException error = assertThrows(CredencialesInvalidasException.class,
                () -> servicio.login(new LoginRequest("ventas", "otra")));

        assertEquals(AuthService.MENSAJE_INVALIDO, error.getMessage());
    }

    @Test
    void login_conUsuarioInexistente_dalElMismoMensajeQueUnaClaveIncorrecta() {
        when(repositorio.findByUsuario("fantasma")).thenReturn(Optional.empty());

        CredencialesInvalidasException error = assertThrows(CredencialesInvalidasException.class,
                () -> servicio.login(new LoginRequest("fantasma", "x")));

        assertEquals(AuthService.MENSAJE_INVALIDO, error.getMessage());
    }

    @Test
    void validar_aceptaUnTokenEmitidoYRechazaUnoDesconocido() {
        when(repositorio.findByUsuario("ventas")).thenReturn(Optional.of(ventas));
        String token = servicio.login(new LoginRequest("ventas", "ventas123")).token();

        assertEquals("ventas", servicio.validar(token).usuario());
        assertThrows(CredencialesInvalidasException.class, () -> servicio.validar("token-falso"));
        assertThrows(CredencialesInvalidasException.class, () -> servicio.validar(null));
    }

    @Test
    void logout_invalidaElToken() {
        when(repositorio.findByUsuario("ventas")).thenReturn(Optional.of(ventas));
        String token = servicio.login(new LoginRequest("ventas", "ventas123")).token();

        servicio.logout(token);

        assertThrows(CredencialesInvalidasException.class, () -> servicio.validar(token));
    }

    private RegistroRequest registro() {
        return new RegistroRequest("Ana Pérez", "12.345.678-k", "Ana@Correo.cl", "Ana_01", "secreta1", null);
    }

    @Test
    void registrar_creaUnaCuentaAdministradorConClaveEncriptadaYSesionIniciada() {
        when(repositorio.existsByUsuario("ana_01")).thenReturn(false);
        when(repositorio.existsByCorreo("ana@correo.cl")).thenReturn(false);
        when(repositorio.existsByRut("12345678-K")).thenReturn(false);
        when(repositorio.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        LoginResponse respuesta = servicio.registrar(registro());

        assertEquals("Administrador", respuesta.perfil());
        assertEquals("ana_01", respuesta.usuario());
        assertNotNull(respuesta.token());

        ArgumentCaptor<Usuario> capturado = ArgumentCaptor.forClass(Usuario.class);
        verify(repositorio).save(capturado.capture());
        assertEquals("12345678-K", capturado.getValue().getRut());
        assertEquals("ana@correo.cl", capturado.getValue().getCorreo());
        assertNotEquals("secreta1", capturado.getValue().getClaveHash());
        assertTrue(codificador.matches("secreta1", capturado.getValue().getClaveHash()));
    }

    @Test
    void registrar_conUsuarioRepetido_lanzaConflictoYNoGuarda() {
        when(repositorio.existsByUsuario("ana_01")).thenReturn(true);

        assertThrows(ConflictoException.class, () -> servicio.registrar(registro()));

        verify(repositorio, never()).save(any(Usuario.class));
    }

    @Test
    void registrar_conCorreoRepetido_lanzaConflicto() {
        when(repositorio.existsByUsuario("ana_01")).thenReturn(false);
        when(repositorio.existsByCorreo("ana@correo.cl")).thenReturn(true);

        assertThrows(ConflictoException.class, () -> servicio.registrar(registro()));
    }

    @Test
    void registrar_conRutRepetido_lanzaConflicto() {
        when(repositorio.existsByUsuario("ana_01")).thenReturn(false);
        when(repositorio.existsByCorreo("ana@correo.cl")).thenReturn(false);
        when(repositorio.existsByRut("12345678-K")).thenReturn(true);

        assertThrows(ConflictoException.class, () -> servicio.registrar(registro()));
    }

    // ---------------------------------------------------------------- roles
    @Test
    void registrar_conPerfilIndicado_creaLaCuentaConEseRol() {
        when(repositorio.existsByUsuario("ana_01")).thenReturn(false);
        when(repositorio.existsByCorreo("ana@correo.cl")).thenReturn(false);
        when(repositorio.existsByRut("12345678-K")).thenReturn(false);
        when(repositorio.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        LoginResponse respuesta = servicio.registrar(
                new RegistroRequest("Ana Pérez", "12.345.678-k", "Ana@Correo.cl", "Ana_01", "secreta1", "Auditor"));

        assertEquals("Auditor", respuesta.perfil());
    }

    @Test
    void registrar_conPerfilInexistente_lanzaSolicitudInvalida() {
        assertThrows(SolicitudInvalidaException.class, () -> servicio.registrar(
                new RegistroRequest("Ana Pérez", "12.345.678-k", "ana@correo.cl", "ana_01", "secreta1", "Jefe")));
    }

    // ---------------------------------------------------------------- recuperar contraseña
    @Test
    void solicitarRecuperacion_conCorreoExistente_entregaUnCodigoDeSeisDigitos() {
        when(repositorio.findByCorreo("ventas@cappucare.cl")).thenReturn(Optional.of(ventas));

        String codigo = servicio.solicitarRecuperacion(new RecuperarRequest("Ventas@Cappucare.cl")).codigoSimulado();

        assertTrue(codigo.matches("\\d{6}"));
    }

    @Test
    void solicitarRecuperacion_conCorreoInexistente_lanzaNoEncontrado() {
        when(repositorio.findByCorreo("nadie@correo.cl")).thenReturn(Optional.empty());

        assertThrows(NoEncontradoException.class,
                () -> servicio.solicitarRecuperacion(new RecuperarRequest("nadie@correo.cl")));
    }

    @Test
    void restablecer_conCodigoCorrecto_cambiaLaClaveYElCodigoSeUsaUnaVez() {
        when(repositorio.findByCorreo("ventas@cappucare.cl")).thenReturn(Optional.of(ventas));
        when(repositorio.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
        String codigo = servicio.solicitarRecuperacion(new RecuperarRequest("ventas@cappucare.cl")).codigoSimulado();

        servicio.restablecer(new RestablecerRequest("ventas@cappucare.cl", codigo, "nuevaClave1"));

        assertTrue(codificador.matches("nuevaClave1", ventas.getClaveHash()));
        assertThrows(SolicitudInvalidaException.class,
                () -> servicio.restablecer(new RestablecerRequest("ventas@cappucare.cl", codigo, "otraClave2")));
    }

    @Test
    void restablecer_conCodigoIncorrecto_lanzaSolicitudInvalidaYNoCambiaLaClave() {
        when(repositorio.findByCorreo("ventas@cappucare.cl")).thenReturn(Optional.of(ventas));
        servicio.solicitarRecuperacion(new RecuperarRequest("ventas@cappucare.cl"));

        assertThrows(SolicitudInvalidaException.class,
                () -> servicio.restablecer(new RestablecerRequest("ventas@cappucare.cl", "abcdef", "nuevaClave1")));

        assertTrue(codificador.matches("ventas123", ventas.getClaveHash()));
    }

    @Test
    void restablecer_sinHaberSolicitadoCodigo_lanzaSolicitudInvalida() {
        assertThrows(SolicitudInvalidaException.class,
                () -> servicio.restablecer(new RestablecerRequest("ventas@cappucare.cl", "123456", "nuevaClave1")));
    }

    // ---------------------------------------------------------------- modificar perfil
    private String iniciarSesionDeVentas() {
        when(repositorio.findByUsuario("ventas")).thenReturn(Optional.of(ventas));
        return servicio.login(new LoginRequest("ventas", "ventas123")).token();
    }

    @Test
    void actualizarPerfil_cambiaNombreYCorreo() {
        String token = iniciarSesionDeVentas();
        when(repositorio.existsByCorreo("nuevo@correo.cl")).thenReturn(false);
        when(repositorio.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        LoginResponse respuesta = servicio.actualizarPerfil(token,
                new ActualizarPerfilRequest("Nombre Nuevo", "Nuevo@Correo.cl", null, null));

        assertEquals("Nombre Nuevo", respuesta.nombre());
        assertEquals("nuevo@correo.cl", respuesta.correo());
        assertEquals("Vendedor", respuesta.perfil());
    }

    @Test
    void actualizarPerfil_conClaveActualCorrecta_cambiaLaContrasena() {
        String token = iniciarSesionDeVentas();
        when(repositorio.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        servicio.actualizarPerfil(token,
                new ActualizarPerfilRequest("Vendedor Cappucare", "ventas@cappucare.cl", "ventas123", "claveNueva9"));

        assertTrue(codificador.matches("claveNueva9", ventas.getClaveHash()));
    }

    @Test
    void actualizarPerfil_conClaveActualIncorrecta_lanzaSolicitudInvalida() {
        String token = iniciarSesionDeVentas();

        assertThrows(SolicitudInvalidaException.class, () -> servicio.actualizarPerfil(token,
                new ActualizarPerfilRequest("Vendedor Cappucare", "ventas@cappucare.cl", "mala", "claveNueva9")));
    }

    @Test
    void actualizarPerfil_conCorreoDeOtraCuenta_lanzaConflicto() {
        String token = iniciarSesionDeVentas();
        when(repositorio.existsByCorreo("otro@correo.cl")).thenReturn(true);

        assertThrows(ConflictoException.class, () -> servicio.actualizarPerfil(token,
                new ActualizarPerfilRequest("Vendedor Cappucare", "otro@correo.cl", null, null)));
    }

    @Test
    void actualizarPerfil_conTokenInvalido_lanzaCredencialesInvalidas() {
        assertThrows(CredencialesInvalidasException.class, () -> servicio.actualizarPerfil("falso",
                new ActualizarPerfilRequest("Vendedor Cappucare", "ventas@cappucare.cl", null, null)));
    }
}
