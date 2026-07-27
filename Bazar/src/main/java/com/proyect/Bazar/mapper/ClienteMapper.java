package com.proyect.Bazar.mapper;

import com.proyect.Bazar.dto.cliente.ClienteRequestDTO;
import com.proyect.Bazar.dto.cliente.ClienteResponseDTO;
import com.proyect.Bazar.entity.Cliente;
import org.springframework.stereotype.Component;

@Component
public class ClienteMapper {

    public Cliente toEntity(ClienteRequestDTO dto) {
        Cliente cliente = new Cliente();
        cliente.setNombre(dto.nombre());
        cliente.setApellido(dto.apellido());
        cliente.setDni(dto.dni());
        return cliente;
    }

    /** Vuelca el DTO sobre una entidad existente, sin tocar el id (caso PUT). */
    public void updateEntity(Cliente cliente, ClienteRequestDTO dto) {
        cliente.setNombre(dto.nombre());
        cliente.setApellido(dto.apellido());
        cliente.setDni(dto.dni());
    }

    public ClienteResponseDTO toResponse(Cliente cliente) {
        return new ClienteResponseDTO(
                cliente.getIdCliente(),
                cliente.getNombre(),
                cliente.getApellido(),
                cliente.getDni());
    }
}
