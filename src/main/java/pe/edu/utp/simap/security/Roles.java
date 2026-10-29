package pe.edu.utp.simap.security;

/** Nombres de rol normalizados (mayusculas) tal como se usan en las autoridades ROLE_*. */
public final class Roles {
    private Roles() {}

    public static final String SSOMA = "SSOMA";
    public static final String SUPERVISOR = "SUPERVISOR";
    public static final String OPERATIVO = "OPERATIVO";
    public static final String GERENCIA = "GERENCIA";
    public static final String ADMINISTRADOR = "ADMINISTRADOR";

    public static String normalizar(String nombreRol) {
        return nombreRol == null ? "" : nombreRol.trim().toUpperCase();
    }
}
