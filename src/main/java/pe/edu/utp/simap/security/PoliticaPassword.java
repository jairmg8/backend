package pe.edu.utp.simap.security;

import pe.edu.utp.simap.exception.ApiException;

/** Reglas minimas de contrasena para usuarios internos. */
public final class PoliticaPassword {
    private PoliticaPassword() {}

    public static void validar(String password, String email) {
        if (password == null || password.length() < 8 || password.length() > 100) {
            throw ApiException.solicitudInvalida("La contrasena debe tener entre 8 y 100 caracteres");
        }
        if (!password.matches(".*[A-Za-z].*") || !password.matches(".*\\d.*")) {
            throw ApiException.solicitudInvalida("La contrasena debe incluir letras y numeros");
        }
        if (email != null && password.toLowerCase().contains(email.split("@")[0].toLowerCase())) {
            throw ApiException.solicitudInvalida("La contrasena no debe contener el usuario");
        }
    }
}
