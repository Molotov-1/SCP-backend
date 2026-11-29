package com.scp.api.Repository;

import com.scp.api.Model.Usuario;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RepositoryUsuario extends JpaRepository<Usuario, Integer> {
    boolean existsByCorreo(String correo);
    java.util.Optional<Usuario> findByCorreo(String correo);
    List<Usuario> findByNombreIgnoreCaseOrCorreoIgnoreCase(String nombre, String correo);
}