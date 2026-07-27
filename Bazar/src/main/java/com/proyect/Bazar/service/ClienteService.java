package com.proyect.Bazar.service;

import com.proyect.Bazar.dto.cliente.ClienteRequestDTO;
import com.proyect.Bazar.dto.cliente.ClienteResponseDTO;

import java.util.List;

public interface ClienteService {

    ClienteResponseDTO crear(ClienteRequestDTO dto);

    List<ClienteResponseDTO> listarTodos();

    ClienteResponseDTO buscarPorId(Long idCliente);

    ClienteResponseDTO actualizar(Long idCliente, ClienteRequestDTO dto);

    void eliminar(Long idCliente);
}
