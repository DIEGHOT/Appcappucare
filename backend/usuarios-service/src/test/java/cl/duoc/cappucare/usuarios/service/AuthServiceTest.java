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

import cl.duoc.cappucare.usuarios.dto.LoginRequest;
import cl.duoc.cappucare.usuarios.dto.LoginResponse;
import cl.duoc.cappucare.usuarios.dto.RegistroRequest;
import cl.duoc.cappucare.usuarios.exception.ConflictoException;
import cl.duoc.cappucare.usuarios.exception.CredencialesInvalidasException;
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
        return new RegistroRequest("Ana Pérez", "12.345.678-k", "Ana@Correo.cl", "Ana_01", "secreta1");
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
}
