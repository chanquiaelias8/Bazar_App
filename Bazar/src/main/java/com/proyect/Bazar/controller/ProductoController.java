package com.proyect.Bazar.controller;

import com.proyect.Bazar.dto.producto.ProductoRequestDTO;
import com.proyect.Bazar.dto.producto.ProductoResponseDTO;
import com.proyect.Bazar.exception.ApiError;
import com.proyect.Bazar.service.ProductoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/productos")
@Tag(name = "Productos", description = "Alta, baja, modificación y consulta de productos del bazar")
public class ProductoController {

    private final ProductoService productoService;

    public ProductoController(ProductoService productoService) {
        this.productoService = productoService;
    }

    /** POST /productos -> 201 Created + header Location con la URL del recurso nuevo. */
    @PostMapping
    @Operation(summary = "Crear un producto",
            description = "Registra un producto nuevo. El código lo genera la base de datos.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Producto creado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<ProductoResponseDTO> crear(@Valid @RequestBody ProductoRequestDTO dto) {
        ProductoResponseDTO creado = productoService.crear(dto);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{codigoProducto}")
                .buildAndExpand(creado.codigoProducto())
                .toUri();
        return ResponseEntity.created(location).body(creado);
    }

    /** GET /productos -> 200 con la lista (vacía si no hay productos, no 404). */
    @GetMapping
    @Operation(summary = "Listar todos los productos",
            description = "Devuelve una lista vacía si no hay productos cargados.")
    @ApiResponse(responseCode = "200", description = "Listado de productos")
    public ResponseEntity<List<ProductoResponseDTO>> listarTodos() {
        return ResponseEntity.ok(productoService.listarTodos());
    }

    /**
     * GET /productos/falta_stock -> productos con cantidad_disponible < 5.
     * Va declarado antes que /{codigoProducto} por claridad; Spring resuelve
     * primero el path literal frente al template, así que no hay ambigüedad.
     */
    @GetMapping("/falta_stock")
    @Operation(summary = "Productos con faltante de stock",
            description = "Devuelve los productos cuya cantidad disponible es menor a 5.")
    @ApiResponse(responseCode = "200", description = "Productos con stock por debajo del umbral")
    public ResponseEntity<List<ProductoResponseDTO>> listarFaltaStock() {
        return ResponseEntity.ok(productoService.listarFaltaStock());
    }

    /** GET /productos/{codigoProducto} -> 200, o 404 vía ResourceNotFoundException. */
    @GetMapping("/{codigoProducto}")
    @Operation(summary = "Buscar un producto por código")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto encontrado"),
            @ApiResponse(responseCode = "404", description = "El producto no existe",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<ProductoResponseDTO> buscarPorId(@PathVariable Long codigoProducto) {
        return ResponseEntity.ok(productoService.buscarPorId(codigoProducto));
    }

    /** PUT /productos/{codigoProducto} -> 200 con el producto actualizado. */
    @PutMapping("/{codigoProducto}")
    @Operation(summary = "Editar un producto",
            description = "Reemplaza todos los datos del producto indicado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto actualizado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "El producto no existe",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<ProductoResponseDTO> actualizar(@PathVariable Long codigoProducto,
                                                          @Valid @RequestBody ProductoRequestDTO dto) {
        return ResponseEntity.ok(productoService.actualizar(codigoProducto, dto));
    }

    /** DELETE /productos/{codigoProducto} -> 204 No Content (sin body). */
    @DeleteMapping("/{codigoProducto}")
    @Operation(summary = "Eliminar un producto",
            description = "No se puede eliminar un producto que figure en alguna venta.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Producto eliminado"),
            @ApiResponse(responseCode = "404", description = "El producto no existe",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "409", description = "El producto figura en una venta",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<Void> eliminar(@PathVariable Long codigoProducto) {
        productoService.eliminar(codigoProducto);
        return ResponseEntity.noContent().build();
    }
}
