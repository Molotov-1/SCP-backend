package com.scp.api.Service;

import com.scp.api.DTO.LoginRequestDTO;
import com.scp.api.DTO.LoginResponseDTO;
import com.scp.api.DTO.UsuarioDTO;
import com.scp.api.DTO.UsuarioRequestDTO;
import com.scp.api.Model.Usuario;
import com.scp.api.Repository.RepositoryUsuario;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @Mock
    private RepositoryUsuario usuarioRepository;

    @Mock
    private JwtEncoder jwtEncoder;

    @InjectMocks
    private UsuarioService usuarioService;

    @Test
    void guardarEncriptaLaClaveYAsignaElRolUsuario() {
        UsuarioRequestDTO datos = datos("Matias", "matias@scp.cl", "clave123");

        when(usuarioRepository.existsByCorreo("matias@scp.cl")).thenReturn(false);
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocacion -> {
            Usuario guardado = invocacion.getArgument(0);
            guardado.setId(7);
            return guardado;
        });

        UsuarioDTO resultado = usuarioService.guardar(datos);

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        Usuario guardado = captor.getValue();

        assertEquals(7, resultado.getId());
        assertEquals("usuario", resultado.getRol());
        assertEquals("usuario", guardado.getRol());
        assertNotEquals("clave123", guardado.getClave());
        assertTrue(encoder.matches("clave123", guardado.getClave()));
    }

    @Test
    void guardarConCorreoRepetidoDevuelve409() {
        when(usuarioRepository.existsByCorreo("matias@scp.cl")).thenReturn(true);

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> usuarioService.guardar(datos("Matias", "matias@scp.cl", "clave123")));

        assertEquals(409, error.getStatusCode().value());
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void obtenerTodosDevuelveLosUsuariosSinLaClave() {
        when(usuarioRepository.findAll()).thenReturn(List.of(
                usuario(1, "Ana", "ana@scp.cl", "hash", "admin")));

        List<UsuarioDTO> resultado = usuarioService.obtenerTodos();

        assertEquals(1, resultado.size());
        assertEquals("Ana", resultado.get(0).getNombre());
        assertEquals("admin", resultado.get(0).getRol());
    }

    @Test
    void buscarPorIDInexistenteDevuelve404() {
        when(usuarioRepository.findById(9)).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> usuarioService.buscarPorID(9));

        assertEquals(404, error.getStatusCode().value());
    }

    @Test
    void actualizarSinClaveConservaLaClaveAnterior() {
        String hash = encoder.encode("original");
        Usuario existente = usuario(1, "Ana", "ana@scp.cl", hash, "usuario");

        when(usuarioRepository.findById(1)).thenReturn(Optional.of(existente));
        when(usuarioRepository.save(existente)).thenReturn(existente);

        UsuarioRequestDTO datos = datos("Ana Maria", "ana@scp.cl", null);

        UsuarioDTO resultado = usuarioService.actualizar(1, datos);

        assertEquals("Ana Maria", resultado.getNombre());
        assertEquals(hash, existente.getClave());
    }

    @Test
    void actualizarConClaveNuevaLaEncripta() {
        Usuario existente = usuario(1, "Ana", "ana@scp.cl", encoder.encode("original"), "usuario");

        when(usuarioRepository.findById(1)).thenReturn(Optional.of(existente));
        when(usuarioRepository.save(existente)).thenReturn(existente);

        usuarioService.actualizar(1, datos("Ana", "ana@scp.cl", "nueva-clave"));

        assertTrue(encoder.matches("nueva-clave", existente.getClave()));
    }

    @Test
    void actualizarConUnCorreoNuevoYLibreLoGuarda() {
        Usuario existente = usuario(1, "Ana", "ana@scp.cl", encoder.encode("original"), "usuario");

        when(usuarioRepository.findById(1)).thenReturn(Optional.of(existente));
        when(usuarioRepository.existsByCorreo("nuevo@scp.cl")).thenReturn(false);
        when(usuarioRepository.save(existente)).thenReturn(existente);

        UsuarioDTO resultado = usuarioService.actualizar(1, datos("Ana", "nuevo@scp.cl", null));

        assertEquals("nuevo@scp.cl", resultado.getCorreo());
        verify(usuarioRepository).save(existente);
    }

    @Test
    void actualizarConElCorreoDeOtroUsuarioDevuelve409() {
        Usuario existente = usuario(1, "Ana", "ana@scp.cl", encoder.encode("original"), "usuario");

        when(usuarioRepository.findById(1)).thenReturn(Optional.of(existente));
        when(usuarioRepository.existsByCorreo("otro@scp.cl")).thenReturn(true);

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> usuarioService.actualizar(1, datos("Ana", "otro@scp.cl", null)));

        assertEquals(409, error.getStatusCode().value());
        assertEquals("ana@scp.cl", existente.getCorreo());
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void actualizarConSuPropioCorreoNoLoValidaContraLaBaseDeDatos() {
        Usuario existente = usuario(1, "Ana", "ana@scp.cl", encoder.encode("original"), "usuario");

        when(usuarioRepository.findById(1)).thenReturn(Optional.of(existente));
        when(usuarioRepository.save(existente)).thenReturn(existente);

        usuarioService.actualizar(1, datos("Ana Maria", "ana@scp.cl", null));

        verify(usuarioRepository, never()).existsByCorreo(any());
    }

    @Test
    void eliminarBorraElUsuarioExistente() {
        when(usuarioRepository.existsById(1)).thenReturn(true);

        usuarioService.eliminar(1);

        verify(usuarioRepository).deleteById(1);
    }

    @Test
    void eliminarUnUsuarioInexistenteDevuelve404() {
        when(usuarioRepository.existsById(9)).thenReturn(false);

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> usuarioService.eliminar(9));

        assertEquals(404, error.getStatusCode().value());
        verify(usuarioRepository, never()).deleteById(any());
    }

    @Test
    void iniciarSesionConCredencialesCorrectasDevuelveElToken() {
        Usuario existente = usuario(3, "Ana", "ana@scp.cl", encoder.encode("secreta"), "admin");

        when(usuarioRepository.findByNombreIgnoreCaseOrCorreoIgnoreCase("ana", "ana"))
                .thenReturn(List.of(existente));
        when(jwtEncoder.encode(any(JwtEncoderParameters.class))).thenReturn(tokenFalso());

        LoginResponseDTO respuesta = usuarioService.iniciarSesion(login("  ana  ", "secreta"));

        assertEquals("token-de-prueba", respuesta.getToken());
        assertEquals(3, respuesta.getId());
        assertEquals("Ana", respuesta.getNombre());
        assertEquals("ana@scp.cl", respuesta.getCorreo());
        assertEquals("admin", respuesta.getRol());
    }

    @Test
    void elTokenIncluyeElRolElIdYElCorreo() {
        Usuario existente = usuario(3, "Ana", "ana@scp.cl", encoder.encode("secreta"), "admin");

        when(usuarioRepository.findByNombreIgnoreCaseOrCorreoIgnoreCase("ana@scp.cl", "ana@scp.cl"))
                .thenReturn(List.of(existente));
        when(jwtEncoder.encode(any(JwtEncoderParameters.class))).thenReturn(tokenFalso());

        usuarioService.iniciarSesion(login("ana@scp.cl", "secreta"));

        ArgumentCaptor<JwtEncoderParameters> captor = ArgumentCaptor.forClass(JwtEncoderParameters.class);
        verify(jwtEncoder).encode(captor.capture());

        assertEquals("admin", captor.getValue().getClaims().getClaimAsString("rol"));
        assertEquals("ana@scp.cl", captor.getValue().getClaims().getSubject());
        Integer idEnElToken = captor.getValue().getClaims().getClaim("id");
        assertEquals(3, idEnElToken);
        assertTrue(captor.getValue().getClaims().getExpiresAt()
                .isAfter(captor.getValue().getClaims().getIssuedAt()));
    }

    @Test
    void iniciarSesionConClaveIncorrectaDevuelve401() {
        Usuario existente = usuario(3, "Ana", "ana@scp.cl", encoder.encode("secreta"), "usuario");

        when(usuarioRepository.findByNombreIgnoreCaseOrCorreoIgnoreCase("ana", "ana"))
                .thenReturn(List.of(existente));

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> usuarioService.iniciarSesion(login("ana", "incorrecta")));

        assertEquals(401, error.getStatusCode().value());
        verifyNoInteractions(jwtEncoder);
    }

    @Test
    void iniciarSesionConUsuarioInexistenteDevuelve401() {
        when(usuarioRepository.findByNombreIgnoreCaseOrCorreoIgnoreCase("nadie", "nadie"))
                .thenReturn(List.of());

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> usuarioService.iniciarSesion(login("nadie", "secreta")));

        assertEquals(401, error.getStatusCode().value());
        verifyNoInteractions(jwtEncoder);
    }

    private UsuarioRequestDTO datos(String nombre, String correo, String clave) {
        UsuarioRequestDTO datos = new UsuarioRequestDTO();
        datos.setNombre(nombre);
        datos.setCorreo(correo);
        datos.setClave(clave);
        return datos;
    }

    private LoginRequestDTO login(String usuario, String clave) {
        LoginRequestDTO datos = new LoginRequestDTO();
        datos.setUsuario(usuario);
        datos.setClave(clave);
        return datos;
    }

    private Usuario usuario(Integer id, String nombre, String correo, String clave, String rol) {
        return new Usuario(id, nombre, correo, clave, rol);
    }

    private Jwt tokenFalso() {
        return Jwt.withTokenValue("token-de-prueba")
                .header("alg", "HS256")
                .subject("prueba")
                .build();
    }
}