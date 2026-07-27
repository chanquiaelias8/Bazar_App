package com.proyect.Bazar.controller;

import com.proyect.Bazar.dto.producto.ProductoResponseDTO;
import com.proyect.Bazar.dto.venta.MayorVentaDTO;
import com.proyect.Bazar.dto.venta.ResumenVentasDiaDTO;
import com.proyect.Bazar.dto.venta.VentaRequestDTO;
import com.proyect.Bazar.dto.venta.VentaResponseDTO;
import com.proyect.Bazar.exception.ApiError;
import com.proyect.Bazar.service.VentaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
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
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/ventas")
@Tag(name = "Ventas", description = "Registro de ventas y consultas sobre la facturación")
public class VentaController {

    private final VentaService ventaService;

    public VentaController(VentaService ventaService) {
        this.ventaService = ventaService;
    }

    /** POST /ventas -> 201. Puede dar 404 (cliente/producto inexistente) o 409 (sin stock). */
    @PostMapping
    @Operation(summary = "Registrar una venta",
            description = """
                    Se envían el id del cliente y los códigos de los productos; el total lo
                    calcula el servidor sumando el costo de cada producto. Registrar la venta
                    descuenta una unidad del stock de cada producto.

                    Un mismo producto no puede repetirse dentro de la venta.
                    """)
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Venta registrada"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "El cliente o algún producto no existe",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "409", description = "Stock insuficiente o producto repetido",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<VentaResponseDTO> crear(@Valid @RequestBody VentaRequestDTO dto) {
        VentaResponseDTO creada = ventaService.crear(dto);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{codigoVenta}")
                .buildAndExpand(creada.codigoVenta())
                .toUri();
        return ResponseEntity.created(location).body(creada);
    }

    /** GET /ventas -> 200 con todas las ventas y su detalle. */
    @GetMapping
    @Operation(summary = "Listar todas las ventas",
            description = "Incluye el cliente y el detalle de productos de cada venta.")
    @ApiResponse(responseCode = "200", description = "Listado de ventas")
    public ResponseEntity<List<VentaResponseDTO>> listarTodas() {
        return ResponseEntity.ok(ventaService.listarTodas());
    }

    /** GET /ventas/mayor_venta -> la venta de mayor monto. */
    @GetMapping("/mayor_venta")
    @Operation(summary = "Venta de mayor monto",
            description = "Devuelve código, total, cantidad de productos, y nombre y apellido del cliente.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Venta de mayor monto"),
            @ApiResponse(responseCode = "404", description = "No hay ventas registradas",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<MayorVentaDTO> mayorVenta() {
        return ResponseEntity.ok(ventaService.mayorVenta());
    }

    /** GET /ventas/productos/{codigoVenta} -> productos de esa venta. */
    @GetMapping("/productos/{codigoVenta}")
    @Operation(summary = "Productos de una venta")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Productos de la venta"),
            @ApiResponse(responseCode = "404", description = "La venta no existe",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<List<ProductoResponseDTO>> listarProductosDeVenta(
            @PathVariable Long codigoVenta) {
        return ResponseEntity.ok(ventaService.listarProductosDeVenta(codigoVenta));
    }

    /**
     * GET /ventas/{codigoVenta} -> una venta.
     *
     * El `:\\d+` restringe el path variable a dígitos. Sin esa restricción,
     * esta ruta y la de abajo (/ventas/{fechaVenta}) serían el mismo patrón
     * y Spring levantaría con un error de mapeo ambiguo.
     * Ej: /ventas/7
     */
    @GetMapping("/{codigoVenta:\\d+}")
    @Operation(summary = "Buscar una venta por código",
            description = "El código debe ser numérico: así se distingue de la consulta por fecha.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Venta encontrada"),
            @ApiResponse(responseCode = "404", description = "La venta no existe",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<VentaResponseDTO> buscarPorId(
            @Parameter(description = "Código numérico de la venta", example = "1")
            @PathVariable Long codigoVenta) {
        return ResponseEntity.ok(ventaService.buscarPorId(codigoVenta));
    }

    /**
     * GET /ventas/{fechaVenta} -> monto total recaudado y cantidad de ventas del día.
     * Restringido al formato ISO yyyy-MM-dd, que nunca puede confundirse con un id.
     * Ej: /ventas/2026-07-26
     */
    @GetMapping("/{fechaVenta:\\d{4}-\\d{2}-\\d{2}}")
    @Operation(summary = "Resumen de ventas de un día",
            description = """
                    Monto total recaudado y cantidad de ventas de la fecha indicada,
                    en formato ISO `yyyy-MM-dd`.

                    Un día sin ventas devuelve 200 con monto 0 y cantidad 0, no 404.
                    """)
    @ApiResponse(responseCode = "200", description = "Resumen del día")
    public ResponseEntity<ResumenVentasDiaDTO> resumenPorFecha(
            @Parameter(description = "Fecha en formato yyyy-MM-dd", example = "2026-07-26")
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaVenta) {
        return ResponseEntity.ok(ventaService.resumenPorFecha(fechaVenta));
    }

    /** PUT /ventas/{codigoVenta} -> 200. Repone el stock viejo y descuenta el nuevo. */
    @PutMapping("/{codigoVenta}")
    @Operation(summary = "Editar una venta",
            description = "Repone al inventario los productos de la venta anterior y descuenta los nuevos.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Venta actualizada"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "La venta, el cliente o algún producto no existe",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "409", description = "Stock insuficiente o producto repetido",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<VentaResponseDTO> actualizar(@PathVariable Long codigoVenta,
                                                       @Valid @RequestBody VentaRequestDTO dto) {
        return ResponseEntity.ok(ventaService.actualizar(codigoVenta, dto));
    }

    /** DELETE /ventas/{codigoVenta} -> 204. Devuelve el stock al inventario. */
    @DeleteMapping("/{codigoVenta}")
    @Operation(summary = "Eliminar una venta",
            description = "Restituye al inventario el stock de los productos de la venta.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Venta eliminada"),
            @ApiResponse(responseCode = "404", description = "La venta no existe",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<Void> eliminar(@PathVariable Long codigoVenta) {
        ventaService.eliminar(codigoVenta);
        return ResponseEntity.noContent().build();
    }
}
