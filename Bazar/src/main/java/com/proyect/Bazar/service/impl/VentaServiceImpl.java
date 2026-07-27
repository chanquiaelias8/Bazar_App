package com.proyect.Bazar.service.impl;

import com.proyect.Bazar.dto.producto.ProductoResponseDTO;
import com.proyect.Bazar.dto.venta.ItemVentaRequestDTO;
import com.proyect.Bazar.dto.venta.MayorVentaDTO;
import com.proyect.Bazar.dto.venta.ResumenVentasDiaDTO;
import com.proyect.Bazar.dto.venta.VentaRequestDTO;
import com.proyect.Bazar.dto.venta.VentaResponseDTO;
import com.proyect.Bazar.entity.Cliente;
import com.proyect.Bazar.entity.Producto;
import com.proyect.Bazar.entity.Venta;
import com.proyect.Bazar.entity.VentaDetalle;
import com.proyect.Bazar.exception.BusinessException;
import com.proyect.Bazar.exception.ResourceNotFoundException;
import com.proyect.Bazar.mapper.ProductoMapper;
import com.proyect.Bazar.mapper.VentaMapper;
import com.proyect.Bazar.repository.ClienteRepository;
import com.proyect.Bazar.repository.ProductoRepository;
import com.proyect.Bazar.repository.VentaRepository;
import com.proyect.Bazar.service.VentaService;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class VentaServiceImpl implements VentaService {

    private final VentaRepository ventaRepository;
    private final ClienteRepository clienteRepository;
    private final ProductoRepository productoRepository;
    private final VentaMapper ventaMapper;
    private final ProductoMapper productoMapper;

    public VentaServiceImpl(VentaRepository ventaRepository,
                            ClienteRepository clienteRepository,
                            ProductoRepository productoRepository,
                            VentaMapper ventaMapper,
                            ProductoMapper productoMapper) {
        this.ventaRepository = ventaRepository;
        this.clienteRepository = clienteRepository;
        this.productoRepository = productoRepository;
        this.ventaMapper = ventaMapper;
        this.productoMapper = productoMapper;
    }

    @Override
    @Transactional
    public VentaResponseDTO crear(VentaRequestDTO dto) {
        Venta venta = new Venta();
        venta.setFechaVenta(dto.fechaVenta());
        venta.setUnCliente(buscarCliente(dto.idCliente()));

        aplicarItems(venta, dto.items());

        return ventaMapper.toResponse(ventaRepository.save(venta));
    }

    @Override
    @Transactional(readOnly = true)
    public List<VentaResponseDTO> listarTodas() {
        return ventaRepository.findAllConDetalle()
                .stream()
                .map(ventaMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public VentaResponseDTO buscarPorId(Long codigoVenta) {
        return ventaMapper.toResponse(obtenerOFallar(codigoVenta));
    }

    /**
     * El update reemplaza las líneas completas. Para que el stock quede
     * consistente hay que devolver al inventario lo de la venta vieja ANTES de
     * descontar lo nuevo: si no, editar una venta iría comiendo stock en cada
     * edición.
     */
    @Override
    @Transactional
    public VentaResponseDTO actualizar(Long codigoVenta, VentaRequestDTO dto) {
        Venta venta = obtenerOFallar(codigoVenta);

        restituirStock(venta.getDetalles());
        // orphanRemoval borra las líneas viejas al vaciar la colección.
        venta.getDetalles().clear();

        venta.setFechaVenta(dto.fechaVenta());
        venta.setUnCliente(buscarCliente(dto.idCliente()));

        aplicarItems(venta, dto.items());

        return ventaMapper.toResponse(ventaRepository.save(venta));
    }

    /** Al anular una venta el stock vuelve al inventario. */
    @Override
    @Transactional
    public void eliminar(Long codigoVenta) {
        Venta venta = obtenerOFallar(codigoVenta);
        restituirStock(venta.getDetalles());
        ventaRepository.delete(venta);
    }

    /**
     * Los productos de una venta, sin cantidades: cada uno aparece una vez.
     * Para ver cuántas unidades se vendieron de cada uno está GET /ventas/{id},
     * que devuelve las líneas completas.
     */
    @Override
    @Transactional(readOnly = true)
    public List<ProductoResponseDTO> listarProductosDeVenta(Long codigoVenta) {
        return obtenerOFallar(codigoVenta).getDetalles()
                .stream()
                .map(detalle -> productoMapper.toResponse(detalle.getUnProducto()))
                .toList();
    }

    /**
     * Un día sin ventas NO es un 404: la fecha existe, simplemente no se vendió.
     * Se devuelve 200 con montoTotal 0.0 y cantidadVentas 0.
     */
    @Override
    @Transactional(readOnly = true)
    public ResumenVentasDiaDTO resumenPorFecha(LocalDate fecha) {
        Double montoTotal = ventaRepository.sumTotalByFechaVenta(fecha);
        long cantidad = ventaRepository.countByFechaVenta(fecha);
        return new ResumenVentasDiaDTO(fecha, montoTotal, cantidad);
    }

    @Override
    @Transactional(readOnly = true)
    public MayorVentaDTO mayorVenta() {
        // Paso 1: el ID de la venta con mayor total (query liviana, sin fetch).
        Long codigoVenta = ventaRepository
                .findCodigosOrdenadosPorTotalDesc(PageRequest.of(0, 1))
                .stream()
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("No hay ventas registradas"));

        // Paso 2: recién ahora traemos la venta completa con cliente y productos.
        return ventaMapper.toMayorVenta(obtenerOFallar(codigoVenta));
    }

    // ---------- helpers ----------

    private Venta obtenerOFallar(Long codigoVenta) {
        return ventaRepository.findByIdConDetalle(codigoVenta)
                .orElseThrow(() -> new ResourceNotFoundException("Venta", codigoVenta));
    }

    private Cliente buscarCliente(Long idCliente) {
        return clienteRepository.findById(idCliente)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente", idCliente));
    }

    /**
     * Resuelve los items a líneas de la venta, descuenta el stock y recalcula
     * el total. Es el único camino por el que se arma una venta, así que crear
     * y actualizar no pueden divergir en las reglas.
     */
    private void aplicarItems(Venta venta, List<ItemVentaRequestDTO> items) {
        rechazarProductosRepetidos(items);

        for (ItemVentaRequestDTO item : items) {
            Producto producto = productoRepository.findById(item.codigoProducto())
                    .orElseThrow(() ->
                            new ResourceNotFoundException("Producto", item.codigoProducto()));

            venta.agregarDetalle(producto, item.cantidad());
        }

        descontarStock(venta.getDetalles());
        venta.setTotal(calcularTotal(venta.getDetalles()));
    }

    /**
     * Un producto no puede venir en dos líneas de la misma venta.
     *
     * Ya no es una limitación del modelo —la cantidad se expresa en la línea—
     * sino una petición mal formada: quien quiere tres unidades manda cantidad
     * 3, no tres items. Aceptarlo chocaría igual contra el unique constraint
     * (codigo_venta, codigo_producto), y partir el subtotal de un mismo
     * producto en dos filas sólo complica leer la venta.
     */
    private void rechazarProductosRepetidos(List<ItemVentaRequestDTO> items) {
        Set<Long> vistos = new HashSet<>();
        List<Long> repetidos = items.stream()
                .map(ItemVentaRequestDTO::codigoProducto)
                .filter(codigo -> !vistos.add(codigo))
                .distinct()
                .toList();

        if (!repetidos.isEmpty()) {
            throw new BusinessException(
                    "Cada producto debe figurar en una sola línea; usá la cantidad. "
                            + "Códigos repetidos: " + repetidos);
        }
    }

    /**
     * Valida stock y descuenta la cantidad de cada línea. Los productos vienen
     * "managed" desde el repositorio, así que el dirty checking de Hibernate
     * persiste el cambio al cerrar la transacción: no hace falta un save()
     * explícito.
     *
     * Se valida todo antes de descontar nada, para no dejar el stock a medio
     * modificar. (De todas formas @Transactional haría rollback, pero la
     * validación previa da un mensaje de error mucho más claro.)
     */
    private void descontarStock(List<VentaDetalle> detalles) {
        for (VentaDetalle detalle : detalles) {
            Producto producto = detalle.getUnProducto();

            if (producto.getCantidadDisponible() < detalle.getCantidad()) {
                throw new BusinessException(
                        "Stock insuficiente para el producto '%s' (código %d). Pedidas: %s, disponibles: %s"
                                .formatted(producto.getNombre(),
                                        producto.getCodigoProducto(),
                                        detalle.getCantidad(),
                                        producto.getCantidadDisponible()));
            }
        }

        detalles.forEach(d -> {
            Producto p = d.getUnProducto();
            p.setCantidadDisponible(p.getCantidadDisponible() - d.getCantidad());
        });
    }

    private void restituirStock(List<VentaDetalle> detalles) {
        detalles.forEach(d -> {
            Producto p = d.getUnProducto();
            p.setCantidadDisponible(p.getCantidadDisponible() + d.getCantidad());
        });
    }

    private Double calcularTotal(List<VentaDetalle> detalles) {
        return detalles.stream()
                .mapToDouble(VentaDetalle::subtotal)
                .sum();
    }
}
