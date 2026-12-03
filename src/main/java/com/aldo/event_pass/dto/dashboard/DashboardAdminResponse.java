package com.aldo.event_pass.dto.dashboard;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import com.aldo.event_pass.enums.EstadoEvento;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class DashboardAdminResponse {

    private Long totalBoletosVendidos;
    private BigDecimal totalIngresos;
    private Long totalEventos;
    private Long totalTiposBoleto;
    private Map<EstadoEvento, Long> totalEventosPorEstado;
    private List<EventoBoletosVendidosResponse> boletosVendidosPorEvento;
    private Long totalBoletosReservados;
    private Long totalBoletosUsados;
    private Long totalUsuariosRegistrados;
    private Long totalUsuariosActivos;
    private Long totalUsuariosInactivos;
}
