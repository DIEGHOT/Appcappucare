package cl.duoc.cappucare.usuarios.dto;

import cl.duoc.cappucare.usuarios.model.Usuario;

/** Respuesta del inicio de sesión. Nunca incluye la contraseña ni su hash. */
public record LoginResponse(String usuario, String nombre, String perfil, String token, String correo) {

    public static LoginResponse desde(Usuario u, String token) {
        return new LoginResponse(u.getUsuario(), u.getNombre(), u.getPerfil(), token, u.getCorreo());
    }
}
