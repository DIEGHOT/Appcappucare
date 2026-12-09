package cl.duoc.cappucare.usuarios.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Persona autorizada a usar la aplicación (datos ficticios para el desarrollo académico). */
@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String usuario;

    @Column(nullable = false, length = 80)
    private String nombre;

    /** Bodeguero, Vendedor o Administrador (coincide con el perfil responsable de los movimientos). */
    @Column(nullable = false, length = 20)
    private String perfil;

    /** RUT ficticio normalizado, sin puntos y con guion (ej: 12345678-9). */
    @Column(unique = true, length = 12)
    private String rut;

    @Column(unique = true, length = 100)
    private String correo;

    /** Hash BCrypt: la contraseña nunca se guarda en texto plano. */
    @Column(nullable = false, length = 100)
    private String claveHash;

    public Long getId() { return id; }
    public String getUsuario() { return usuario; }
    public void setUsuario(String usuario) { this.usuario = usuario; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getPerfil() { return perfil; }
    public void setPerfil(String perfil) { this.perfil = perfil; }
    public String getRut() { return rut; }
    public void setRut(String rut) { this.rut = rut; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public String getClaveHash() { return claveHash; }
    public void setClaveHash(String claveHash) { this.claveHash = claveHash; }
}
