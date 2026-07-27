package com.proyect.Bazar.mapper;

import com.proyect.Bazar.dto.venta.ItemVentaResponseDTO;
import com.proyect.Bazar.dto.venta.MayorVentaDTO;
import com.proyect.Bazar.dto.venta.VentaResponseDTO;
import com.proyect.Bazar.entity.Venta;
import com.proyect.Bazar.entity.VentaDetalle;
import org.springframework.stereotype.Component;

/**
 * Este mapper es el que justifica haberlos hecho a mano: no hay un toEntity()
 * simétrico, porque construir una Venta a partir del DTO exige ir a la base
 * a resolver el Cliente y los Productos por ID. Esa lógica es de negocio y
 * vive en VentaServiceImpl, no acá.
 */
@Component
public class VentaMapper {

    private final ClienteMapper clienteMapper;
    private final ProductoMapper productoMapper;

    public VentaMapper(ClienteMapper clienteMapper, ProductoMapper productoMapper) {
        this.clienteMapper = clienteMapper;
        this.productoMapper = productoMapper;
    }

    /** Debe invocarse dentro de una transacción con las relaciones ya cargadas. */
    public VentaResponseDTO toResponse(Venta venta) {
        return new VentaResponseDTO(
                venta.getCodigoVenta(),
                venta.getFechaVenta(),
                venta.getTotal(),
                clienteMapper.toResponse(venta.getUnCliente()),
                venta.getDetalles()
                        .stream()
                        .map(this::toItem)
                        .toList());
    }

    public ItemVentaResponseDTO toItem(VentaDetalle detalle) {
        return new ItemVentaResponseDTO(
                productoMapper.toResponse(detalle.getUnProducto()),
                detalle.getCantidad(),
                detalle.subtotal());
    }

    /**
     * `cantidadProductos` suma las cantidades de las líneas, no cuenta las
     * líneas: una venta de 10 unidades de un solo artículo movió 10 productos,
     * y contar 1 haría que la "mayor venta" se describiera con un número que
     * no explica su total.
     */
    public MayorVentaDTO toMayorVenta(Venta venta) {
        double unidades = venta.getDetalles()
                .stream()
                .mapToDouble(VentaDetalle::getCantidad)
                .sum();

        return new MayorVentaDTO(
                venta.getCodigoVenta(),
                venta.getTotal(),
                unidades,
                venta.getUnCliente().getNombre(),
                venta.getUnCliente().getApellido());
    }
}
