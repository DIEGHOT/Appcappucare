package cl.duoc.cappucare.usuarios.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Datos editables del perfil. Para cambiar la contraseña se envían claveActual y claveNueva (ambas opcionales). */
public record ActualizarPerfilRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(min = 3, max = 80, message = "El nombre debe tener entre 3 y 80 caracteres")
        String nombre,

        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "El correo no es válido")
        @Size(max = 100, message = "El correo no puede superar 100 caracteres")
        String correo,

        String claveActual,

        @Size(min = 6, max = 60, message = "La contraseña debe tener entre 6 y 60 caracteres")
        String claveNueva
) {
}
