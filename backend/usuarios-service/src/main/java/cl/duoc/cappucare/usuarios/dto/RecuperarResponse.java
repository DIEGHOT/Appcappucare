package cl.duoc.cappucare.usuarios.dto;

/**
 * Respuesta de la solicitud de recuperación. En un sistema real el código se enviaría por correo;
 * como el prototipo no tiene servidor de correo, se devuelve aquí para poder probar el flujo.
 */
public record RecuperarResponse(String mensaje, String codigoSimulado) {
}
