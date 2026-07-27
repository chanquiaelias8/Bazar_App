package com.proyect.Bazar.service;

import com.proyect.Bazar.dto.producto.ProductoResponseDTO;
import com.proyect.Bazar.dto.venta.MayorVentaDTO;
import com.proyect.Bazar.dto.venta.ResumenVentasDiaDTO;
import com.proyect.Bazar.dto.venta.VentaRequestDTO;
import com.proyect.Bazar.dto.venta.VentaResponseDTO;

import java.time.LocalDate;
import java.util.List;

public interface VentaService {

    VentaResponseDTO crear(VentaRequestDTO dto);

    List<VentaResponseDTO> listarTodas();

    VentaResponseDTO buscarPorId(Long codigoVenta);

    VentaResponseDTO actualizar(Long codigoVenta, VentaRequestDTO dto);

    void eliminar(Long codigoVenta);

    /** GET /ventas/productos/{codigo_venta} */
    List<ProductoResponseDTO> listarProductosDeVenta(Long codigoVenta);

    /** GET /ventas/{fecha_venta} -> monto total y cantidad de ventas del día. */
    ResumenVentasDiaDTO resumenPorFecha(LocalDate fecha);

    /** GET /ventas/mayor_venta -> la venta de mayor monto. */
    MayorVentaDTO mayorVenta();
}
