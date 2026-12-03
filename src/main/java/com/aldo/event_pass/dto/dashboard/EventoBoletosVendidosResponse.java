package com.aldo.event_pass.dto.dashboard;

import java.math.BigDecimal;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class EventoBoletosVendidosResponse {

    private Long eventoId;
    private String nombreEvento;
    private BigDecimal totalIngresos;
    private Long totalTiposBoleto;
    private Long totalBoletosVendidos;
    private List<TipoBoletoVentaResponse> tiposBoleto;
}
