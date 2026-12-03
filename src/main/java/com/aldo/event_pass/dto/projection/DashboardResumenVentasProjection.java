package com.aldo.event_pass.dto.projection;

import java.math.BigDecimal;

public interface DashboardResumenVentasProjection {

    Long getTotalBoletosVendidos();

    BigDecimal getTotalIngresos();

    Long getTotalBoletosReservados();
}
