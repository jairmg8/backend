package pe.edu.utp.simap.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "EstadoReporte")
@Getter @Setter @NoArgsConstructor
public class EstadoReporte {
    public static final String NUEVO = "NUEVO";
    public static final String EN_REVISION = "EN_REVISION";
    public static final String EN_PROCESO = "EN_PROCESO";
    public static final String SUBSANADO = "SUBSANADO";
    public static final String CERRADO = "CERRADO";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdEstado")
    private Integer id;

    @Column(name = "Nombre", nullable = false, length = 30)
    private String nombre;

    @Column(name = "Orden", nullable = false)
    private Integer orden;
}
