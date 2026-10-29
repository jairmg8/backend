package pe.edu.utp.simap.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "Empresa")
@Getter @Setter @NoArgsConstructor
public class Empresa {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdEmpresa")
    private Integer id;

    @Column(name = "RazonSocial", nullable = false, length = 200)
    private String razonSocial;

    @Column(name = "RUC", length = 20)
    private String ruc;

    /** PORTUARIA, LOGISTICA, TERCERA, OTRA */
    @Column(name = "Tipo", nullable = false, length = 30)
    private String tipo;

    @Column(name = "Contacto", length = 150)
    private String contacto;

    @Column(name = "Telefono", length = 20)
    private String telefono;

    @Column(name = "Activo", nullable = false)
    private Boolean activo = true;
}
