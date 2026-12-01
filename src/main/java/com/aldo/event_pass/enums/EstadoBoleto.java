package com.aldo.event_pass.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Estado del boleto", example = "ACTIVO", allowableValues = {"RESERVADO", "ACTIVO", "UTILIZADO", "INVALIDADO"})
public enum EstadoBoleto {
    RESERVADO,
    ACTIVO,
    UTILIZADO,
    INVALIDADO
}
