package com.proyect.Bazar.service.impl;

import com.proyect.Bazar.dto.cliente.ClienteRequestDTO;
import com.proyect.Bazar.dto.cliente.ClienteResponseDTO;
import com.proyect.Bazar.entity.Cliente;
import com.proyect.Bazar.exception.BusinessException;
import com.proyect.Bazar.exception.ResourceNotFoundException;
import com.proyect.Bazar.mapper.ClienteMapper;
import com.proyect.Bazar.repository.ClienteRepository;
import com.proyect.Bazar.repository.VentaRepository;
import com.proyect.Bazar.service.ClienteService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ClienteServiceImpl implements ClienteService {

    private final ClienteRepository clienteRepository;
    private final VentaRepository ventaRepository;
    private final ClienteMapper clienteMapper;

    public ClienteServiceImpl(ClienteRepository clienteRepository,
                              VentaRepository ventaRepository,
                              ClienteMapper clienteMapper) {
        this.clienteRepository = clienteRepository;
        this.ventaRepository = ventaRepository;
        this.clienteMapper = clienteMapper;
    }

    @Override
    @Transactional
    public ClienteResponseDTO crear(ClienteRequestDTO dto) {
        if (clienteRepository.existsByDni(dto.dni())) {
            throw new BusinessException("Ya existe un cliente con el DNI " + dto.dni());
        }
        Cliente cliente = clienteMapper.toEntity(dto);
        return clienteMapper.toResponse(clienteRepository.save(cliente));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClienteResponseDTO> listarTodos() {
        return clienteRepository.findAll()
                .stream()
                .map(clienteMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ClienteResponseDTO buscarPorId(Long idCliente) {
        return clienteMapper.toResponse(obtenerOFallar(idCliente));
    }

    @Override
    @Transactional
    public ClienteResponseDTO actualizar(Long idCliente, ClienteRequestDTO dto) {
        Cliente cliente = obtenerOFallar(idCliente);
        // Excluye al propio cliente: editar sin cambiar el DNI no debe dar conflicto.
        if (clienteRepository.existsByDniAndIdClienteNot(dto.dni(), idCliente)) {
            throw new BusinessException("Ya existe otro cliente con el DNI " + dto.dni());
        }
        clienteMapper.updateEntity(cliente, dto);
        return clienteMapper.toResponse(clienteRepository.save(cliente));
    }

    @Override
    @Transactional
    public void eliminar(Long idCliente) {
        Cliente cliente = obtenerOFallar(idCliente);
        // Borrar un cliente con ventas rompería la FK de `ventas`. Chequeamos antes
        // para dar un 409 con un mensaje entendible en vez del error de integridad crudo.
        if (ventaRepository.existsByUnClienteIdCliente(idCliente)) {
            throw new BusinessException(
                    "No se puede eliminar el cliente porque tiene ventas registradas");
        }
        clienteRepository.delete(cliente);
    }

    /**
     * Único punto donde se lanza el 404 de Cliente.
     * VentaService lo va a necesitar para resolver el cliente de una venta.
     */
    private Cliente obtenerOFallar(Long idCliente) {
        return clienteRepository.findById(idCliente)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente", idCliente));
    }
}
