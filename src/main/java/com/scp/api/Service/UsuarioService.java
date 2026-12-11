package com.scp.api.Service;

import com.scp.api.DTO.LoginRequestDTO;
import com.scp.api.DTO.LoginResponseDTO;
import com.scp.api.DTO.UsuarioDTO;
import com.scp.api.DTO.UsuarioRequestDTO;
import com.scp.api.Model.Usuario;
import com.scp.api.Repository.RepositoryUsuario;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UsuarioService {

    private final RepositoryUsuario usuarioRepository;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final JwtEncoder jwtEncoder;

    public UsuarioService(RepositoryUsuario usuarioRepository, JwtEncoder jwtEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.jwtEncoder = jwtEncoder;
    }

    public List<UsuarioDTO> obtenerTodos() {
        return usuarioRepository.findAll().stream()
                .map(this::convertirADTO)
                .toList();
    }

    public UsuarioDTO buscarPorID(Integer id) {
        return convertirADTO(buscarEntidad(id));
    }

    public UsuarioDTO guardar(UsuarioRequestDTO datos) {
        if (usuarioRepository.existsByCorreo(datos.getCorreo())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El correo ya está registrado"
            );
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

        boolean correoCambio = !usuario.getCorreo().equals(datos.getCorreo());

        if (correoCambio && usuarioRepository.existsByCorreo(datos.getCorreo())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El correo ya está registrado"
            );
        }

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
        return usuarioRepository.findById(id)
                .orElseThrow(() -> noEncontrado(id));
    }

    private ResponseStatusException noEncontrado(Integer id) {
        return new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Usuario con ID " + id + " no existe"
        );
    }

    private void aplicarDatos(Usuario usuario, UsuarioRequestDTO datos) {
        usuario.setNombre(datos.getNombre());
        usuario.setCorreo(datos.getCorreo());

        if (datos.getClave() != null && !datos.getClave().isBlank()) {
            usuario.setClave(passwordEncoder.encode(datos.getClave()));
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

    public LoginResponseDTO iniciarSesion(LoginRequestDTO datos) {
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

        Instant ahora = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("scp-api")
                .issuedAt(ahora)
                .expiresAt(ahora.plus(8, ChronoUnit.HOURS))
                .subject(usuario.getCorreo())
                .claim("id", usuario.getId())
                .claim("nombre", usuario.getNombre())
                .claim("rol", usuario.getRol())
                .build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();

        String token = jwtEncoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();

        LoginResponseDTO respuesta = new LoginResponseDTO();
        respuesta.setToken(token);
        respuesta.setId(usuario.getId());
        respuesta.setNombre(usuario.getNombre());
        respuesta.setCorreo(usuario.getCorreo());
        respuesta.setRol(usuario.getRol());

        return respuesta;
    }
}