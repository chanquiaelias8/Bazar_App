package com.proyect.Bazar.service.impl;

import com.proyect.Bazar.dto.producto.ProductoRequestDTO;
import com.proyect.Bazar.dto.producto.ProductoResponseDTO;
import com.proyect.Bazar.entity.Producto;
import com.proyect.Bazar.exception.BusinessException;
import com.proyect.Bazar.exception.ResourceNotFoundException;
import com.proyect.Bazar.mapper.ProductoMapper;
import com.proyect.Bazar.repository.ProductoRepository;
import com.proyect.Bazar.repository.VentaRepository;
import com.proyect.Bazar.service.ProductoService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProductoServiceImpl implements ProductoService {

    /** Umbral de stock bajo definido por el requerimiento /productos/falta_stock. */
    private static final double UMBRAL_FALTA_STOCK = 5.0;

    private final ProductoRepository productoRepository;
    private final VentaRepository ventaRepository;
    private final ProductoMapper productoMapper;

    /**
     * Inyección por constructor: los campos quedan final (no se pueden reasignar),
     * las dependencias son obligatorias y la clase se puede instanciar en un test
     * sin levantar el contexto de Spring. Con un solo constructor, @Autowired sobra.
     */
    public ProductoServiceImpl(ProductoRepository productoRepository,
                               VentaRepository ventaRepository,
                               ProductoMapper productoMapper) {
        this.productoRepository = productoRepository;
        this.ventaRepository = ventaRepository;
        this.productoMapper = productoMapper;
    }

    @Override
    @Transactional
    public ProductoResponseDTO crear(ProductoRequestDTO dto) {
        Producto producto = productoMapper.toEntity(dto);
        return productoMapper.toResponse(productoRepository.save(producto));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductoResponseDTO> listarTodos() {
        return productoRepository.findAll()
                .stream()
                .map(productoMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProductoResponseDTO buscarPorId(Long codigoProducto) {
        return productoMapper.toResponse(obtenerOFallar(codigoProducto));
    }

    @Override
    @Transactional
    public ProductoResponseDTO actualizar(Long codigoProducto, ProductoRequestDTO dto) {
        Producto producto = obtenerOFallar(codigoProducto);
        productoMapper.updateEntity(producto, dto);
        // No hace falta llamar a save(): dentro de la transacción la entidad está
        // "managed" y Hibernate detecta el cambio (dirty checking) al hacer flush.
        // Lo dejo explícito igual porque se lee mejor y no tiene costo.
        return productoMapper.toResponse(productoRepository.save(producto));
    }

    @Override
    @Transactional
    public void eliminar(Long codigoProducto) {
        // Verificamos primero para poder responder 404 en vez de 500,
        // que es lo que haría deleteById() con un id inexistente.
        Producto producto = obtenerOFallar(codigoProducto);
        // Un producto que ya figura en una venta no se puede borrar: se llevaría
        // puesto el histórico de esa venta (y su total dejaría de cuadrar).
        if (ventaRepository.existsByDetallesUnProductoCodigoProducto(codigoProducto)) {
            throw new BusinessException(
                    "No se puede eliminar el producto porque figura en al menos una venta");
        }
        productoRepository.delete(producto);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductoResponseDTO> listarFaltaStock() {
        return productoRepository.findByCantidadDisponibleLessThan(UMBRAL_FALTA_STOCK)
                .stream()
                .map(productoMapper::toResponse)
                .toList();
    }

    /**
     * Único punto donde se lanza el 404 de Producto.
     * Devuelve la entidad (no el DTO) para que lo puedan reutilizar
     * otros services —VentaService va a necesitarlo— sin re-mapear.
     */
    private Producto obtenerOFallar(Long codigoProducto) {
        return productoRepository.findById(codigoProducto)
                .orElseThrow(() -> new ResourceNotFoundException("Producto", codigoProducto));
    }
}
