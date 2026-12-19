package com.petsalud.backendpetsalud.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Representa una orden de reposicion generada automatica o manualmente hacia un proveedor
 * cuando el stock de un producto cae por debajo del umbral minimo configurado.
 */
@Entity
@Table(name = "pedidos_proveedor")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PedidoProveedor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long productoId;

    private String productoNombre;

    private String categoria;

    private String sucursal;

    private String proveedor;

    private Integer stockAlMomento;

    private Integer umbralMinimo;

    private Integer cantidadSolicitada;

    private String estado; // PENDIENTE, ENVIADO, RECIBIDO, CANCELADO

    private LocalDateTime fechaSolicitud;

    private LocalDateTime fechaRecepcion;
}
