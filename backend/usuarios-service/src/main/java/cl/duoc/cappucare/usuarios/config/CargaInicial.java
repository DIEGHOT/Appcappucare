package cl.duoc.cappucare.usuarios.config;

import cl.duoc.cappucare.usuarios.model.Usuario;
import cl.duoc.cappucare.usuarios.repository.UsuarioRepository;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Usuarios ficticios para pruebas académicas; se cargan solo si la tabla está vacía. */
@Configuration
public class CargaInicial {

    @Bean
    PasswordEncoder codificadorDeClaves() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    CommandLineRunner cargarUsuarios(UsuarioRepository repositorio, PasswordEncoder codificador) {
        return args -> {
            // Se agregan solo los que faltan: así una base ya creada también recibe al Auditor.
            List<Usuario> iniciales = List.of(
                    usuario("admin", "Administrador Cappucare", "Administrador", "11111111-1", "admin@cappucare.cl", "admin123", codificador),
                    usuario("bodega", "Bodeguero Cappucare", "Bodeguero", "22222222-2", "bodega@cappucare.cl", "bodega123", codificador),
                    usuario("ventas", "Vendedor Cappucare", "Vendedor", "33333333-3", "ventas@cappucare.cl", "ventas123", codificador),
                    usuario("auditor", "Auditor Cappucare", "Auditor", "44444444-4", "auditor@cappucare.cl", "auditor123", codificador)
            );
            iniciales.stream()
                    .filter(u -> !repositorio.existsByUsuario(u.getUsuario()))
                    .forEach(repositorio::save);
        };
    }

    private Usuario usuario(String login, String nombre, String perfil, String rut, String correo,
                            String clave, PasswordEncoder codificador) {
        Usuario u = new Usuario();
        u.setUsuario(login);
        u.setNombre(nombre);
        u.setPerfil(perfil);
        u.setRut(rut);
        u.setCorreo(correo);
        u.setClaveHash(codificador.encode(clave));
        return u;
    }
}
