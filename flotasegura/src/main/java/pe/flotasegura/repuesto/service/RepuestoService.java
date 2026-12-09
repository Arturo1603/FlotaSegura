package pe.flotasegura.repuesto.service;

import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.common.exception.ReglaNegocioException;
import pe.flotasegura.repuesto.dto.MovimientoInventarioRequest;
import pe.flotasegura.repuesto.dto.MovimientoInventarioResponse;
import pe.flotasegura.repuesto.dto.RepuestoRequest;
import pe.flotasegura.repuesto.model.MovimientoInventario;
import pe.flotasegura.repuesto.model.Repuesto;
import pe.flotasegura.repuesto.repository.MovimientoInventarioRepository;
import pe.flotasegura.repuesto.repository.RepuestoRepository;
import pe.flotasegura.usuario.model.Usuario;
import pe.flotasegura.usuario.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class RepuestoService {

    private final RepuestoRepository repuestoRepository;
    private final MovimientoInventarioRepository movimientoInventarioRepository;
    private final UsuarioRepository usuarioRepository;

    public RepuestoService(RepuestoRepository repuestoRepository,
                           MovimientoInventarioRepository movimientoInventarioRepository,
                           UsuarioRepository usuarioRepository) {
        this.repuestoRepository = repuestoRepository;
        this.movimientoInventarioRepository = movimientoInventarioRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional
    public Repuesto registrar(RepuestoRequest request) {
        if (repuestoRepository.existsByCodigoIgnoreCase(request.codigo())) {
            throw new ReglaNegocioException("Ya existe un repuesto con el código indicado.");
        }
        Repuesto repuesto = new Repuesto(
                request.codigo(),
                request.nombre(),
                request.unidadMedida(),
                request.stockActual(),
                request.stockMinimo(),
                request.costoUnitario()
        );
        return repuestoRepository.save(repuesto);
    }

    @Transactional(readOnly = true)
    public List<Repuesto> listar() {
        return repuestoRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Repuesto buscarPorId(Long id) {
        return repuestoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un repuesto con el ID " + id + "."));
    }

    @Transactional
    public Repuesto actualizar(Long id, RepuestoRequest request) {
        Repuesto repuesto = buscarPorId(id);
        if (repuestoRepository.existsByCodigoIgnoreCaseAndIdNot(request.codigo(), id)) {
            throw new ReglaNegocioException("Ya existe un repuesto con el código indicado.");
        }
        repuesto.setCodigo(request.codigo());
        repuesto.setNombre(request.nombre());
        repuesto.setUnidadMedida(request.unidadMedida());
        repuesto.setStockMinimo(request.stockMinimo());
        repuesto.setCostoUnitario(request.costoUnitario());
        return repuestoRepository.save(repuesto);
    }

    @Transactional
    public void eliminar(Long id) {
        Repuesto repuesto = buscarPorId(id);
        repuestoRepository.delete(repuesto);
    }

    @Transactional
    public MovimientoInventario registrarMovimiento(
            Long repuestoId,
            Long usuarioId,
            MovimientoInventarioRequest request) {

        Repuesto repuesto = buscarPorId(repuestoId);

        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un usuario con el ID " + usuarioId + "."));

        String tipo = request.tipo().toUpperCase();

        if (!tipo.equals("ENTRADA") && !tipo.equals("SALIDA")) {
            throw new ReglaNegocioException(
                    "El tipo de movimiento debe ser ENTRADA o SALIDA.");
        }

        if (tipo.equals("SALIDA")) {
            if (repuesto.getStockActual() < request.cantidad()) {
                throw new ReglaNegocioException(
                        "El stock actual es insuficiente para realizar la salida.");
            }

            repuesto.setStockActual(
                    repuesto.getStockActual() - request.cantidad());
        } else {
            repuesto.setStockActual(
                    repuesto.getStockActual() + request.cantidad());
        }

        repuestoRepository.save(repuesto);

        MovimientoInventario movimiento = new MovimientoInventario(
                repuesto,
                usuario,
                tipo,
                request.cantidad(),
                request.motivo(),
                LocalDateTime.now()
        );

        return movimientoInventarioRepository.save(movimiento);
    }

    @Transactional(readOnly = true)
    public List<MovimientoInventarioResponse> listarMovimientos(Long repuestoId) {
        Repuesto repuesto = buscarPorId(repuestoId);
        List<MovimientoInventario> movimientos =
                movimientoInventarioRepository.findByRepuestoIdOrderByFechaDesc(repuestoId);
        // Saldo anclado al stock actual: una edición manual del stock puede desincronizar el historial.
        List<MovimientoInventarioResponse> respuesta = new ArrayList<>(movimientos.size());
        int saldo = repuesto.getStockActual();
        for (MovimientoInventario movimiento : movimientos) {
            respuesta.add(MovimientoInventarioResponse.from(movimiento, saldo));
            if ("ENTRADA".equalsIgnoreCase(movimiento.getTipo())) {
                saldo -= movimiento.getCantidad();
            } else {
                saldo += movimiento.getCantidad();
            }
        }
        return respuesta;
    }
}
