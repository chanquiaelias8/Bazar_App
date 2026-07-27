package com.proyect.Bazar.repository;

import com.proyect.Bazar.entity.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    /** Para validar DNI duplicado al crear. */
    boolean existsByDni(String dni);

    /**
     * Para validar DNI duplicado al editar: "¿existe OTRO cliente con este DNI?".
     * Sin el `AndIdClienteNot`, un PUT que no cambia el DNI daría falso positivo
     * porque encontraría al propio cliente que se está editando.
     */
    boolean existsByDniAndIdClienteNot(String dni, Long idCliente);
}
