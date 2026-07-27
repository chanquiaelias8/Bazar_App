package com.proyect.Bazar.controller;

import com.proyect.Bazar.dto.cliente.ClienteRequestDTO;
import com.proyect.Bazar.dto.cliente.ClienteResponseDTO;
import com.proyect.Bazar.exception.ApiError;
import com.proyect.Bazar.service.ClienteService;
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
@RequestMapping("/clientes")
@Tag(name = "Clientes", description = "Alta, baja, modificación y consulta de clientes")
public class ClienteController {

    private final ClienteService clienteService;

    public ClienteController(ClienteService clienteService) {
        this.clienteService = clienteService;
    }

    /** POST /clientes -> 201 Created, o 409 si el DNI ya existe. */
    @PostMapping
    @Operation(summary = "Crear un cliente",
            description = "El DNI debe tener entre 7 y 8 dígitos y no puede repetirse.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Cliente creado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "409", description = "Ya existe un cliente con ese DNI",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<ClienteResponseDTO> crear(@Valid @RequestBody ClienteRequestDTO dto) {
        ClienteResponseDTO creado = clienteService.crear(dto);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{idCliente}")
                .buildAndExpand(creado.idCliente())
                .toUri();
        return ResponseEntity.created(location).body(creado);
    }

    /** GET /clientes -> 200 con la lista (vacía si no hay clientes). */
    @GetMapping
    @Operation(summary = "Listar todos los clientes")
    @ApiResponse(responseCode = "200", description = "Listado de clientes")
    public ResponseEntity<List<ClienteResponseDTO>> listarTodos() {
        return ResponseEntity.ok(clienteService.listarTodos());
    }

    /** GET /clientes/{idCliente} -> 200, o 404 si no existe. */
    @GetMapping("/{idCliente}")
    @Operation(summary = "Buscar un cliente por id")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cliente encontrado"),
            @ApiResponse(responseCode = "404", description = "El cliente no existe",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<ClienteResponseDTO> buscarPorId(@PathVariable Long idCliente) {
        return ResponseEntity.ok(clienteService.buscarPorId(idCliente));
    }

    /** PUT /clientes/{idCliente} -> 200 con el cliente actualizado. */
    @PutMapping("/{idCliente}")
    @Operation(summary = "Editar un cliente")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cliente actualizado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "El cliente no existe",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "409", description = "Otro cliente ya usa ese DNI",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<ClienteResponseDTO> actualizar(@PathVariable Long idCliente,
                                                         @Valid @RequestBody ClienteRequestDTO dto) {
        return ResponseEntity.ok(clienteService.actualizar(idCliente, dto));
    }

    /** DELETE /clientes/{idCliente} -> 204 No Content. */
    @DeleteMapping("/{idCliente}")
    @Operation(summary = "Eliminar un cliente",
            description = "No se puede eliminar un cliente que tenga ventas registradas.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Cliente eliminado"),
            @ApiResponse(responseCode = "404", description = "El cliente no existe",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "409", description = "El cliente tiene ventas registradas",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<Void> eliminar(@PathVariable Long idCliente) {
        clienteService.eliminar(idCliente);
        return ResponseEntity.noContent().build();
    }
}
