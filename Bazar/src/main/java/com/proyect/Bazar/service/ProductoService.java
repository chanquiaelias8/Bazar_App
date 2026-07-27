package com.proyect.Bazar.service;

import com.proyect.Bazar.dto.producto.ProductoRequestDTO;
import com.proyect.Bazar.dto.producto.ProductoResponseDTO;

import java.util.List;

/**
 * Contrato de la capa de negocio de Producto.
 * El controller depende de esta interfaz, no de la implementación.
 */
public interface ProductoService {

    ProductoResponseDTO crear(ProductoRequestDTO dto);

    List<ProductoResponseDTO> listarTodos();

    ProductoResponseDTO buscarPorId(Long codigoProducto);

    ProductoResponseDTO actualizar(Long codigoProducto, ProductoRequestDTO dto);

    void eliminar(Long codigoProducto);

    /** Productos con cantidad_disponible menor al umbral (requerimiento: < 5). */
    List<ProductoResponseDTO> listarFaltaStock();
}
