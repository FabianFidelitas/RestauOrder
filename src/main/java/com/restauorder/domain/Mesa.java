package com.restauorder.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.io.Serializable;
import java.util.List;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "mesa",uniqueConstraints = {
@UniqueConstraint(name = "uk_mesa_sucursal_numero",columnNames = {"sucursal_id", "numero"})})
public class Mesa implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne
    @JoinColumn(name = "sucursal_id", nullable = false)
    @NotNull(message = "{validacion.debe.seleccionar.una.sucursal}")
    private Sucursal sucursal;

    @Column(nullable = false)
    @NotNull(message = "{validacion.debe.indicar.el.numero.de.mesa}")
    @Min(value = 1,message = "{validacion.el.numero.de.mesa.debe.ser.mayor.que.cero}")
    private Integer numero;

    @Column(nullable = false)
    @NotNull(message = "{validacion.debe.indicar.la.capacidad.de.la.mesa}")
    @Min(value = 1,message = "{validacion.la.capacidad.debe.ser.mayor.que.cero}")
    private Integer capacidad;

    @Column(nullable = false, length = 20)
    @NotBlank(message = "{validacion.el.estado.de.la.mesa.es.obligatorio}")
    @Pattern(regexp = "DISPONIBLE|OCUPADA|RESERVADA|INACTIVA",message = "{validacion.el.estado.de.la.mesa.no.es.valido}"
    )
    private String estado = "DISPONIBLE";

    @OneToMany(mappedBy = "mesa")
    private List<Pedido> pedidos;
}