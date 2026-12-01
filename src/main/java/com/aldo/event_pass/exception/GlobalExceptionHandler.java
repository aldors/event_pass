package com.aldo.event_pass.exception;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.aldo.event_pass.exception.ApiError.ApiError;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestControllerAdvice 
public class GlobalExceptionHandler {
    
    // Manejo de erorres @valid en DTOs de tipo request
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidationErrors(MethodArgumentNotValidException ex) {

        List<String> errors = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> error.getDefaultMessage())
                .collect(Collectors.toList());

        ApiError apiError = new ApiError(
                HttpStatus.BAD_REQUEST.value(),
                "Error de validación",
                errors
        );

        return ResponseEntity.badRequest().body(apiError);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiError> handleAuthentication(AuthenticationException ex) {

        ApiError apiError = new ApiError(
                HttpStatus.UNAUTHORIZED.value(),
                "No autenticado",
                List.of("Se requiere autenticación para realizar esta solicitud")
        );

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(apiError);
    }

    // Manejo de errores de autenticación, como credenciales incorrectas al iniciar sesión
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ApiError> handleBadCredentials(BadCredentialsException ex) {

        ApiError apiError = new ApiError(
                HttpStatus.UNAUTHORIZED.value(),
                "Credenciales incorrectas",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(apiError);
    }

    @ExceptionHandler({ AccessDeniedException.class, AuthorizationDeniedException.class })
    public ResponseEntity<ApiError> handleAccessDenied(Exception ex) {

        ApiError apiError = new ApiError(
                HttpStatus.FORBIDDEN.value(),
                "Acceso denegado",
                List.of("No tienes permiso para realizar esta acción")
        );

        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(apiError);
    }

    // Manejo de concurrencia si dos usuarios intentan registrar
    // el mismo email al mismo tiempo o cualquier violación de una restricción en la base de datos
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> handleDataIntegrityViolation(DataIntegrityViolationException ex) {

        ApiError apiError = new ApiError(
                HttpStatus.CONFLICT.value(),
                "Conflicto de integridad de datos",
                List.of("No fue posible procesar la solicitud debido a una restricción de datos")
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(apiError);
    }

    // Manejo general de excepciones no controladas
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleGeneral(Exception ex) {

        log.error("Error no controlado al procesar la solicitud", ex);

        ApiError apiError = new ApiError(
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                "Error interno del servidor",
                List.of("Ha ocurrido un error inesperado. Inténtalo de nuevo más tarde")
        );

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(apiError);
    }

    /*
        EXCEPCIONES PERSONALIZADAS
    */

    @ExceptionHandler(EmailExistenteException.class)
    public ResponseEntity<ApiError> handleEmailExistente(EmailExistenteException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.CONFLICT.value(),
                "Email en uso por otro usuario",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(apiError);
    }

    @ExceptionHandler(RefreshTokenNoEncontradoException.class)
    public ResponseEntity<ApiError> handleRefreshTokenNoEncontrado(RefreshTokenNoEncontradoException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.NOT_FOUND.value(),
                "Refresh Token no encontrado",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiError);
    }

    @ExceptionHandler(RefreshTokenExpiradoException.class)
    public ResponseEntity<ApiError> handleRefreshTokenExpirado(RefreshTokenExpiradoException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.UNAUTHORIZED.value(),
                "Refresh Token expirado",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(apiError);
    }

    @ExceptionHandler(RefreshTokenNoValidoException.class)
    public ResponseEntity<ApiError> handleRefreshTokenNoValido(RefreshTokenNoValidoException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.UNAUTHORIZED.value(),
                "Refresh Token inválido",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(apiError);
    }

    @ExceptionHandler(UsuarioNoEncontradoException.class)
    public ResponseEntity<ApiError> handleUsuarioNoEncontrado(UsuarioNoEncontradoException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.NOT_FOUND.value(),
                "Usuario no encontrado",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiError);
    }

    @ExceptionHandler(FechaFinPosteriorAInicioException.class)
    public ResponseEntity<ApiError> handleFechaFinPosteriorAInicio(FechaFinPosteriorAInicioException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.BAD_REQUEST.value(),
                "Fechas invalidas",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(apiError);
    }

    @ExceptionHandler(EventoNoEncontradoException.class)
    public ResponseEntity<ApiError> handleEventoNoEncontrado(EventoNoEncontradoException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.NOT_FOUND.value(),
                "Evento no enontrado",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiError);
    }

    @ExceptionHandler(EventosEnBorradorException.class)
    public ResponseEntity<ApiError> handleEventosEnBorrador(EventosEnBorradorException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.CONFLICT.value(),
                "No se puede modificar el evento",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(apiError);
    }

    @ExceptionHandler(BoletoExistenteException.class)
    public ResponseEntity<ApiError> handleBoletoExistente(BoletoExistenteException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.CONFLICT.value(),
                "Boleto existente",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(apiError);
    }

    @ExceptionHandler(PublicarEventoException.class)
    public ResponseEntity<ApiError> handlePublicarEvento(PublicarEventoException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.BAD_REQUEST.value(),
                "No se puede publicar el evento",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(apiError);
    }

    @ExceptionHandler(AlMenosUnBoletoException.class)
    public ResponseEntity<ApiError> handleAlMenosUnBoleto(AlMenosUnBoletoException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.BAD_REQUEST.value(),
                "El evento debe tener un boleto",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(apiError);
    }

    @ExceptionHandler(FechaInicioFuturaException.class)
    public ResponseEntity<ApiError> handleFechaInicioFutura(FechaInicioFuturaException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.BAD_REQUEST.value(),
                "La fecha de inicio debe ser futura",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(apiError);
    }

    @ExceptionHandler(EventoNoDisponibleException.class)
    public ResponseEntity<ApiError> handleEventoNoDisponible(EventoNoDisponibleException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.NOT_FOUND.value(),
                "Evento no disponible",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiError);
    }

    @ExceptionHandler(ReservarBoletosEnEventosPublicadosException.class)
    public ResponseEntity<ApiError> handleReservarBoletosEnEventosPublicados(ReservarBoletosEnEventosPublicadosException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.CONFLICT.value(),
                "No puedes reservar boletos de este evento",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(apiError);
    }

    @ExceptionHandler(EventoIniciadoException.class)
    public ResponseEntity<ApiError> handleEventoIniciado(EventoIniciadoException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.CONFLICT.value(),
                "El evento inició",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(apiError);
    }

    @ExceptionHandler(EventoNoIniciadoException.class)
    public ResponseEntity<ApiError> handleEventoNoIniciado(EventoNoIniciadoException ex) {

        ApiError apiError = new ApiError(
                HttpStatus.CONFLICT.value(),
                "El evento aún no ha iniciado",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(apiError);
    }

    @ExceptionHandler(ExcederMaximosBoletosPorUsuarioException.class)
    public ResponseEntity<ApiError> handleExcederMaximosBoletosPorUsuario(ExcederMaximosBoletosPorUsuarioException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.CONFLICT.value(),
                "No puedes exceder el límite de compra",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(apiError);
    }

    @ExceptionHandler(TipoBoletoInexistenteException.class)
    public ResponseEntity<ApiError> handleTipoBoletoInexistente(TipoBoletoInexistenteException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.NOT_FOUND.value(),
                "Tipo de boleto inexistente",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiError);
    }

    @ExceptionHandler(TipoBoletoNoEncontradoException.class)
    public ResponseEntity<ApiError> handleTipoBoletoNoEncontrado(TipoBoletoNoEncontradoException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.NOT_FOUND.value(),
                "Tipo de boleto no encontrado",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiError);
    }

    @ExceptionHandler(TipoBoletoNoPerteneceAlEventoException.class)
    public ResponseEntity<ApiError> handleTipoBoletoNoPerteneceAlEvento(TipoBoletoNoPerteneceAlEventoException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.CONFLICT.value(),
                "El tipo de boleto no pertenece al evento",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(apiError);
    }

    @ExceptionHandler(InsuficienciaDeBoletosException.class)
    public ResponseEntity<ApiError> handleInsuficienciaDeBoletos(InsuficienciaDeBoletosException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.CONFLICT.value(),
                "No hay suficientes boletos",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(apiError);
    }

    @ExceptionHandler(CompraNoEncontradaException.class)
    public ResponseEntity<ApiError> handleCompraNoEncontrada(CompraNoEncontradaException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.NOT_FOUND.value(),
                "Compra no encontrada",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiError);
    }

    @ExceptionHandler(CompraNoReservadaException.class)
    public ResponseEntity<ApiError> handleCompraNoEReservada(CompraNoReservadaException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.CONFLICT.value(),
                "Compra no reservada",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(apiError);
    }

    @ExceptionHandler(ReservaExpiradaException.class)
    public ResponseEntity<ApiError> handleReservaExpirada(ReservaExpiradaException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.CONFLICT.value(),
                "Reserva expirada",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(apiError);
    }

    @ExceptionHandler(CompraYaPagadaException.class)
    public ResponseEntity<ApiError> handleCompraYaPagada(CompraYaPagadaException ex) {

        ApiError apiError = new ApiError(
                HttpStatus.CONFLICT.value(),
                "Compra ya pagada",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(apiError);
    }

    @ExceptionHandler(BoletoNoEncontradoException.class)
    public ResponseEntity<ApiError> handleBoletoNoEncontrado(BoletoNoEncontradoException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.NOT_FOUND.value(),
                "Boleto no encontrado",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiError);
    }

    @ExceptionHandler(BoletoUtilizadoException.class)
    public ResponseEntity<ApiError> handleBoletoUtilizado(BoletoUtilizadoException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.CONFLICT.value(),
                "Boleto utilizado",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(apiError);
    }

    @ExceptionHandler(BoletoInvalidadoException.class)
    public ResponseEntity<ApiError> handleBoletoInvalidado(BoletoInvalidadoException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.CONFLICT.value(),
                "Boleto invalidado",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(apiError);
    }

    @ExceptionHandler(BoletoNoPagadoException.class)
    public ResponseEntity<ApiError> handleBoletoNoPagado(BoletoNoPagadoException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.PAYMENT_REQUIRED.value(),
                "Boleto no pagado",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.PAYMENT_REQUIRED).body(apiError);
    }

    @ExceptionHandler(EventoFinalizadoException.class)
    public ResponseEntity<ApiError> handleEventoFinalizado(EventoFinalizadoException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.CONFLICT.value(),
                "Evento finalizado",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(apiError);
    }

    @ExceptionHandler(EventoCanceladoException.class)
    public ResponseEntity<ApiError> handleEventoCancelado(EventoCanceladoException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.GONE.value(),
                "Evento cancelado",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.GONE).body(apiError);
    }

    @ExceptionHandler(CancelarEventoException.class)
    public ResponseEntity<ApiError> handleCancelarEvento(CancelarEventoException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.CONFLICT.value(),
                "No se puede cancelar el evento",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(apiError);
    }

    @ExceptionHandler(EliminarBorradorException.class)
    public ResponseEntity<ApiError> handleEliminarBorrador(EliminarBorradorException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.CONFLICT.value(),
                "No se puede eliminar el evento",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(apiError);
    }

    @ExceptionHandler(PermisoDenegadoParaGenerarBoletoException.class)
    public ResponseEntity<ApiError> handlePermisoDenegadoParaGenerarBoleto(PermisoDenegadoParaGenerarBoletoException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.FORBIDDEN.value(),
                "No puedes descargar este boleto",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(apiError);
    }

    @ExceptionHandler(GeneracionPdfException.class)
    public ResponseEntity<ApiError> handleGeneracionPdf(GeneracionPdfException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                "No fue posible generar el boleto pdf",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(apiError);
    }

    @ExceptionHandler(GeneracionQrException.class)
    public ResponseEntity<ApiError> handleGeneracionQr(GeneracionQrException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                "No fue posible generar el código Qr",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(apiError);
    }

    @ExceptionHandler(CompraVaciaException.class)
    public ResponseEntity<ApiError> handleCompraVacia(CompraVaciaException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.CONFLICT.value(),
                "La compra no contiene detalles",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(apiError);
    }

    @ExceptionHandler(CompraInvalidaException.class)
    public ResponseEntity<ApiError> handleCompraInvalida(CompraInvalidaException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.CONFLICT.value(),
                "La compra contiene datos inválidos",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(apiError);
    }

    @ExceptionHandler(CompraNoValidaParaPagarException.class)
    public ResponseEntity<ApiError> handleCompraNoValidaParaPagar(CompraNoValidaParaPagarException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.CONFLICT.value(),
                "La compra no está en un estado válido para pagar",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(apiError);
    }

    @ExceptionHandler(SesionNoCoincideConLaCompraException.class)
    public ResponseEntity<ApiError> handleSesionNoCoincideConLaCompra(SesionNoCoincideConLaCompraException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.CONFLICT.value(),
                "La sesión de pago no coincide con la compra",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(apiError);
    }

    @ExceptionHandler(ImporteDePagoNoCoincidenteException.class)
    public ResponseEntity<ApiError> handleImporteDePagoNoCoincidente(ImporteDePagoNoCoincidenteException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.CONFLICT.value(),
                "El importe o la moneda del pago no coinciden",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(apiError);
    }

    @ExceptionHandler(SesionAbiertaException.class)
    public ResponseEntity<ApiError> handleSesionAbierta(SesionAbiertaException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.CONFLICT.value(),
                "La sesión de pago todavía está abierta",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(apiError);
    }

    @ExceptionHandler(SesionDePagoNoAsociadaException.class)
    public ResponseEntity<ApiError> handleSesionDePagoNoAsociada(SesionDePagoNoAsociadaException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.NOT_FOUND.value(),
                "No existe un pago asociado a la sesión",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiError);
    }

    @ExceptionHandler(SesionDeCheckoutNoDevueltaException.class)
    public ResponseEntity<ApiError> handleSesionDeCheckoutNoDevuelta(SesionDeCheckoutNoDevueltaException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.BAD_GATEWAY.value(),
                "Stripe no devolvió una URL de checkout",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(apiError);
    }

    @ExceptionHandler(NoFuePosibleIniciarCheckoutException.class)
    public ResponseEntity<ApiError> handleNoFuePosibleIniciarCheckout(NoFuePosibleIniciarCheckoutException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.BAD_GATEWAY.value(),
                "No fue posible iniciar el pago con Stripe",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(apiError);
    }

    @ExceptionHandler(SesionDePagoInvalidaException.class)
    public ResponseEntity<ApiError> handleSesionDePagoInvalida(SesionDePagoInvalidaException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.BAD_GATEWAY.value(),
                "Stripe devolvió una sesión de pago inválida",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(apiError);
    }

    @ExceptionHandler(EventoDeWebhookNoAplicableException.class)
    public ResponseEntity<ApiError> handleEventoDeWebhookNoAplicable(EventoDeWebhookNoAplicableException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.BAD_GATEWAY.value(),
                "No se pudo interpretar el evento de Stripe",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(apiError);
    }

    @ExceptionHandler(StripeNoDisponibleException.class)
    public ResponseEntity<ApiError> handleStripeNoDisponible(StripeNoDisponibleException ex) {
            
        ApiError apiError = new ApiError(
                HttpStatus.BAD_GATEWAY.value(),
                "El servicio de pagos no está disponible",
                List.of(ex.getMessage())
        );

        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(apiError);
    }

}
