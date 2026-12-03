package com.aldo.event_pass.dto.projection;

import java.math.BigDecimal;

public interface EventoBoletosVendidosProjection {

    Long getEventoId();

    String getNombreEvento();

    BigDecimal getTotalIngresos();

    Long getTotalTiposBoleto();

    Long getTotalBoletosVendidos();
}
