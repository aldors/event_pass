package com.aldo.event_pass.service.implementaciones;

import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aldo.event_pass.dto.dashboard.DashboardAdminResponse;
import com.aldo.event_pass.dto.dashboard.EventoBoletosVendidosResponse;
import com.aldo.event_pass.dto.dashboard.TipoBoletoVentaResponse;
import com.aldo.event_pass.dto.evento.EventoDetalleResponse;
import com.aldo.event_pass.dto.evento.EventoListadoResponse;
import com.aldo.event_pass.dto.evento.EventoRequest;
import com.aldo.event_pass.dto.evento.EventoResponse;
import com.aldo.event_pass.dto.projection.DashboardResumenVentasProjection;
import com.aldo.event_pass.dto.projection.OcupadosPorTipoBoletoProjection;
import com.aldo.event_pass.dto.projection.TipoBoletoVentaProjection;
import com.aldo.event_pass.dto.tipo_boleto.TipoBoletoDisponibleResponse;
import com.aldo.event_pass.dto.tipo_boleto.TipoBoletoRequest;
import com.aldo.event_pass.dto.tipo_boleto.TipoBoletoResponse;
import com.aldo.event_pass.entity.Evento;
import com.aldo.event_pass.entity.TipoBoleto;
import com.aldo.event_pass.enums.EstadoBoleto;
import com.aldo.event_pass.enums.EstadoEvento;
import com.aldo.event_pass.enums.Role;
import com.aldo.event_pass.exception.AlMenosUnBoletoException;
import com.aldo.event_pass.exception.BoletoExistenteException;
import com.aldo.event_pass.exception.CancelarEventoException;
import com.aldo.event_pass.exception.EliminarBorradorException;
import com.aldo.event_pass.exception.EventoNoEncontradoException;
import com.aldo.event_pass.exception.EventosEnBorradorException;
import com.aldo.event_pass.exception.FechaFinPosteriorAInicioException;
import com.aldo.event_pass.exception.FechaInicioFuturaException;
import com.aldo.event_pass.exception.PublicarEventoException;
import com.aldo.event_pass.mapper.EventoMapper;
import com.aldo.event_pass.mapper.TipoBoletoMapper;
import com.aldo.event_pass.repository.BoletoRepository;
import com.aldo.event_pass.repository.CompraRepository;
import com.aldo.event_pass.repository.DetalleCompraRepository;
import com.aldo.event_pass.repository.EventoRepository;
import com.aldo.event_pass.repository.TipoBoletoRepository;
import com.aldo.event_pass.repository.UsuarioRepository;
import com.aldo.event_pass.service.interfaces.EventoAdminService;
import com.aldo.event_pass.support.EventoEstadoResolver;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EventoAdminServiceImpl implements EventoAdminService {

    private final EventoRepository eventoRepository;
    private final TipoBoletoRepository tipoBoletoRepository;
    private final BoletoRepository boletoRepository;
    private final CompraRepository compraRepository;
    private final DetalleCompraRepository detalleCompraRepository;
    private final UsuarioRepository usuarioRepository;

    @Override
    @Transactional
    public EventoResponse crear(EventoRequest eventoRequest) {

        if(!eventoRequest.getFechaFin().isAfter(eventoRequest.getFechaInicio())){
            throw new FechaFinPosteriorAInicioException();
        }

        Evento evento = EventoMapper.toEntity(eventoRequest);
        return EventoMapper.toResponse(eventoRepository.save(evento));
    }

    @Override
    @Transactional
    public TipoBoletoResponse agregarTipoBoleto(Long eventoId, TipoBoletoRequest tipoBoletoRequest) {
        
        Evento evento = eventoRepository.findById(eventoId)
            .orElseThrow(() -> new EventoNoEncontradoException());

        if(evento.getEstado() != EstadoEvento.BORRADOR){
            throw new EventosEnBorradorException();
        }

        if(tipoBoletoRepository.existsByEventoIdAndNombreIgnoreCase(eventoId, tipoBoletoRequest.getNombre())){
            throw new BoletoExistenteException();
        }

        TipoBoleto tipoBoleto = TipoBoletoMapper.toEntity(tipoBoletoRequest);
        tipoBoleto.setEvento(evento);

        return TipoBoletoMapper.toResponse(tipoBoletoRepository.save(tipoBoleto));
    }

    @Override
    @Transactional
    public EventoResponse publicarEvento(Long eventoId) {
        
        Evento evento = eventoRepository.findById(eventoId)
            .orElseThrow(() -> new EventoNoEncontradoException());

        if(evento.getEstado() != EstadoEvento.BORRADOR) {
            throw new PublicarEventoException();
        }

        long cantidadTiposBoleto = tipoBoletoRepository.countByEventoId(eventoId);

        if(cantidadTiposBoleto == 0) {
            throw new AlMenosUnBoletoException();
        }

        if(!evento.getFechaInicio().isAfter(LocalDateTime.now())) {
            throw new FechaInicioFuturaException();
        }

        if(!evento.getFechaFin().isAfter(evento.getFechaInicio())) {
            throw new FechaFinPosteriorAInicioException();
        }

        evento.setEstado(EstadoEvento.PUBLICADO);

        return EventoMapper.toResponse(eventoRepository.save(evento));
    }

    @Override
    @Transactional
    public EventoResponse cancelarEvento(Long eventoId) {

        Evento evento = eventoRepository.findById(eventoId)
            .orElseThrow(() -> new EventoNoEncontradoException());

        if (EventoEstadoResolver.estadoEfectivo(evento) != EstadoEvento.PUBLICADO) {
            throw new CancelarEventoException();
        }

        evento.setEstado(EstadoEvento.CANCELADO);
        eventoRepository.save(evento);

        // Boletos ACTIVO -> INVALIDADO (UTILIZADO se mantiene).
        // Cubre compras PAGADA y RESERVADA. PAGADA queda intacta como historial.
        boletoRepository.invalidarBoletosActivosPorEvento(eventoId);

        // Reservas pendientes pierden objeto.
        compraRepository.cancelarReservasPorEvento(eventoId);

        return EventoMapper.toResponse(evento);
    }

    @Override
    @Transactional
    public void eliminarBorrador(Long eventoId) {

        Evento evento = eventoRepository.findById(eventoId)
            .orElseThrow(() -> new EventoNoEncontradoException());

        if (evento.getEstado() != EstadoEvento.BORRADOR) {
            throw new EliminarBorradorException();
        }

        eventoRepository.delete(evento);
    }

    @Override
    @Transactional(readOnly = true)
    public List<EventoListadoResponse> obtenerEventos() {
        
        return eventoRepository.findAllByOrderByFechaInicioAsc()
            .stream()
            .map(EventoMapper::toListadoResponse)
            .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public EventoDetalleResponse obtenerEventoPorId(Long eventoId) {

        Evento evento = eventoRepository.findByIdConTiposBoleto(eventoId)
            .orElseThrow(() -> new EventoNoEncontradoException());

        Map<Long, Long> ocupadosPorTipo = detalleCompraRepository.obtenerOcupadosPorEvento(eventoId)
            .stream()
            .collect(Collectors.toMap(
                OcupadosPorTipoBoletoProjection::getTipoBoletoId,
                OcupadosPorTipoBoletoProjection::getOcupados
            ));

        List<TipoBoletoDisponibleResponse> tiposBoleto = evento.getTiposBoleto()
            .stream()
            .map(tipoBoleto -> {
                long ocupados = ocupadosPorTipo.getOrDefault(tipoBoleto.getId(), 0L);
                int disponibles = (int) Math.max(0L, tipoBoleto.getCantidadTotal().longValue() - ocupados);
                return TipoBoletoMapper.toDisponibleResponse(tipoBoleto, disponibles);
            })
            .toList();

        return EventoMapper.toDetalleResponse(evento, tiposBoleto);
    }

    @Override
    @Transactional(readOnly = true)
    public DashboardAdminResponse obtenerDashboardAdmin() {

        DashboardResumenVentasProjection resumen = detalleCompraRepository.obtenerResumenVentas();

        Map<Long, List<TipoBoletoVentaResponse>> tiposBoletoPorEvento = detalleCompraRepository
            .obtenerVentasPorTipoBoleto()
            .stream()
            .collect(Collectors.groupingBy(
                TipoBoletoVentaProjection::getEventoId,
                Collectors.mapping(
                    tipoBoleto -> new TipoBoletoVentaResponse(
                        tipoBoleto.getTipoBoletoId(),
                        tipoBoleto.getNombre(),
                        tipoBoleto.getCantidadVendida()
                    ),
                    Collectors.toList()
                )
            ));

        List<EventoBoletosVendidosResponse> boletosVendidosPorEvento = detalleCompraRepository
            .obtenerVentasPorEvento()
            .stream()
            .map(evento -> new EventoBoletosVendidosResponse(
                evento.getEventoId(),
                evento.getNombreEvento(),
                evento.getTotalIngresos(),
                evento.getTotalTiposBoleto(),
                evento.getTotalBoletosVendidos(),
                tiposBoletoPorEvento.getOrDefault(evento.getEventoId(), List.of())
            ))
            .toList();

        Map<EstadoEvento, Long> totalEventosPorEstado = new EnumMap<>(EstadoEvento.class);
        
        for (EstadoEvento estado : EstadoEvento.values()) {
            totalEventosPorEstado.put(estado, 0L);
        }
        
        eventoRepository.findAll().forEach(evento ->
            totalEventosPorEstado.merge(EventoEstadoResolver.estadoEfectivo(evento), 1L, Long::sum)
        );

        return DashboardAdminResponse.builder()
            .totalBoletosVendidos(resumen.getTotalBoletosVendidos())
            .totalIngresos(resumen.getTotalIngresos())
            .totalEventos(eventoRepository.count())
            .totalTiposBoleto(tipoBoletoRepository.count())
            .totalEventosPorEstado(totalEventosPorEstado)
            .boletosVendidosPorEvento(boletosVendidosPorEvento)
            .totalBoletosReservados(resumen.getTotalBoletosReservados())
            .totalBoletosUsados(boletoRepository.countByEstado(EstadoBoleto.UTILIZADO))
            .totalUsuariosRegistrados(usuarioRepository.countByRol(Role.USER))
            .totalUsuariosActivos(usuarioRepository.countByRolAndActivo(Role.USER, true))
            .totalUsuariosInactivos(usuarioRepository.countByRolAndActivo(Role.USER, false))
            .build();
    }
    
}
