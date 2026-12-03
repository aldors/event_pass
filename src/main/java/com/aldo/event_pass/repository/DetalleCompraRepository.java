package com.aldo.event_pass.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.aldo.event_pass.dto.projection.DashboardResumenVentasProjection;
import com.aldo.event_pass.dto.projection.EventoBoletosVendidosProjection;
import com.aldo.event_pass.dto.projection.OcupadosPorTipoBoletoProjection;
import com.aldo.event_pass.dto.projection.TipoBoletoVentaProjection;
import com.aldo.event_pass.entity.DetalleCompra;

public interface DetalleCompraRepository extends JpaRepository<DetalleCompra, Long> {
    
    @Query("""
    SELECT COALESCE(SUM(dc.cantidad), 0)
    FROM DetalleCompra dc
    WHERE dc.tipoBoleto.id = :tipoBoletoId
    AND (
        dc.compra.estado = PAGADA
        OR
        (
            dc.compra.estado = RESERVADA
            AND dc.compra.fechaExpiracionReserva > CURRENT_TIMESTAMP
        )
    )
    """)
    Long obtenerBoletosOcupados(@Param("tipoBoletoId") Long tipoBoletoId);

    @Query("""
    SELECT dc.tipoBoleto.id AS tipoBoletoId, COALESCE(SUM(dc.cantidad), 0) AS ocupados
    FROM DetalleCompra dc
    WHERE dc.tipoBoleto.evento.id = :eventoId
    AND (
        dc.compra.estado = PAGADA
        OR
        (
            dc.compra.estado = RESERVADA
            AND dc.compra.fechaExpiracionReserva > CURRENT_TIMESTAMP
        )
    )
    GROUP BY dc.tipoBoleto.id
    """)
    List<OcupadosPorTipoBoletoProjection> obtenerOcupadosPorEvento(@Param("eventoId") Long eventoId);

    List<DetalleCompra> findByCompraId(Long compraId);

    @Query("""
        SELECT COALESCE(SUM(CASE WHEN dc.compra.estado = PAGADA THEN dc.cantidad ELSE 0 END), 0) AS totalBoletosVendidos,
                COALESCE(SUM(CASE WHEN dc.compra.estado = PAGADA THEN dc.subtotal ELSE 0 END), 0) AS totalIngresos,
                COALESCE(SUM(CASE WHEN dc.compra.estado = RESERVADA AND dc.compra.fechaExpiracionReserva > CURRENT_TIMESTAMP THEN dc.cantidad ELSE 0 END), 0) AS totalBoletosReservados
        FROM DetalleCompra dc
        """)
    DashboardResumenVentasProjection obtenerResumenVentas();

    @Query("""
        SELECT e.id AS eventoId,
                e.nombre AS nombreEvento,
                COALESCE(SUM(dc.subtotal), 0) AS totalIngresos,
                COUNT(DISTINCT dc.tipoBoleto.id) AS totalTiposBoleto,
                COALESCE(SUM(dc.cantidad), 0) AS totalBoletosVendidos
        FROM DetalleCompra dc
        JOIN dc.tipoBoleto tb
        JOIN tb.evento e
        WHERE dc.compra.estado = PAGADA
        GROUP BY e.id, e.nombre
        ORDER BY e.fechaInicio ASC
        """)
    List<EventoBoletosVendidosProjection> obtenerVentasPorEvento();

    @Query("""
        SELECT e.id AS eventoId,
                tb.id AS tipoBoletoId,
                tb.nombre AS nombre,
                COALESCE(SUM(dc.cantidad), 0) AS cantidadVendida
        FROM DetalleCompra dc
        JOIN dc.tipoBoleto tb
        JOIN tb.evento e
        WHERE dc.compra.estado = PAGADA
        GROUP BY e.id, tb.id, tb.nombre
        ORDER BY tb.nombre ASC
        """)
    List<TipoBoletoVentaProjection> obtenerVentasPorTipoBoleto();
}
