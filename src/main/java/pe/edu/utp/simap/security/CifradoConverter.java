package pe.edu.utp.simap.security;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Cifra/descifra automaticamente la columna al guardar/leer con JPA. */
@Converter
public class CifradoConverter implements AttributeConverter<String, String> {
    @Override
    public String convertToDatabaseColumn(String valor) {
        return valor == null || valor.isBlank() ? null : CifradoDatos.cifrar(valor);
    }

    @Override
    public String convertToEntityAttribute(String columna) {
        return CifradoDatos.descifrar(columna);
    }
}
