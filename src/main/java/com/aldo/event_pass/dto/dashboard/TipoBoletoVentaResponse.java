package com.aldo.event_pass.dto.dashboard;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class TipoBoletoVentaResponse {

    private Long tipoBoletoId;
    private String nombre;
    private Long cantidadVendida;
}
