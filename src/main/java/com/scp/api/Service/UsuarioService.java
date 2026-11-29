package com.scp.api.Service;

import com.scp.api.DTO.LoginRequestDTO;
import com.scp.api.DTO.UsuarioDTO;
import com.scp.api.DTO.UsuarioRequestDTO;
import com.scp.api.Model.Usuario;
import com.scp.api.Repository.RepositoryUsuario;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UsuarioService {
    private final RepositoryUsuario usuarioRepository;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public UsuarioService(RepositoryUsuario usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    public List<UsuarioDTO> obtenerTodos() {
        return usuarioRepository.findAll().stream().map(this::convertirADTO).toList();
    }

    public UsuarioDTO buscarPorID(Integer id) {
        return convertirADTO(buscarEntidad(id));
    }

    public UsuarioDTO guardar(UsuarioRequestDTO datos) {
        if (usuarioRepository.existsByCorreo(datos.getCorreo())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El correo ya está registrado");
        }
        Usuario usuario = new Usuario();
        usuario.setNombre(datos.getNombre());
        usuario.setCorreo(datos.getCorreo());
        usuario.setClave(passwordEncoder.encode(datos.getClave()));
        usuario.setRol("usuario");
        return convertirADTO(usuarioRepository.save(usuario));
    }

    public UsuarioDTO actualizar(Integer id, UsuarioRequestDTO datos) {
        Usuario usuario = buscarEntidad(id);
        aplicarDatos(usuario, datos);
        return convertirADTO(usuarioRepository.save(usuario));
    }

    public void eliminar(Integer id) {
        if (!usuarioRepository.existsById(id)) {
            throw noEncontrado(id);
        }
        usuarioRepository.deleteById(id);
    }

    private Usuario buscarEntidad(Integer id) {
        return usuarioRepository.findById(id).orElseThrow(() -> noEncontrado(id));
    }

    private ResponseStatusException noEncontrado(Integer id) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario con ID " + id + " no existe");
    }

    private void aplicarDatos(Usuario usuario, UsuarioRequestDTO datos) {
        usuario.setNombre(datos.getNombre());
        usuario.setCorreo(datos.getCorreo());
        if (datos.getClave() != null && !datos.getClave().isBlank()) {
            usuario.setClave(passwordEncoder.encode(datos.getClave()));
        }
        if (datos.getRol() != null && !datos.getRol().isBlank()) {
            usuario.setRol(datos.getRol());
        }
    }

    private UsuarioDTO convertirADTO(Usuario usuario) {
        UsuarioDTO dto = new UsuarioDTO();
        dto.setId(usuario.getId());
        dto.setNombre(usuario.getNombre());
        dto.setCorreo(usuario.getCorreo());
        dto.setRol(usuario.getRol());
        return dto;
    }


    public UsuarioDTO iniciarSesion(LoginRequestDTO datos) {
        List<Usuario> usuarios = usuarioRepository.findByNombreIgnoreCaseOrCorreoIgnoreCase(
                datos.getUsuario().trim(),
                datos.getUsuario().trim()
        );

        Usuario usuario = usuarios.stream()
                .filter(item -> passwordEncoder.matches(datos.getClave(), item.getClave()))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Usuario o contraseña incorrectos"
                ));

        return convertirADTO(usuario);
    }

}