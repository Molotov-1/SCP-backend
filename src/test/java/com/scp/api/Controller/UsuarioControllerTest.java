package com.scp.api.Controller;

import com.scp.api.Config.ManejadorErrores;
import com.scp.api.DTO.LoginRequestDTO;
import com.scp.api.DTO.LoginResponseDTO;
import com.scp.api.DTO.UsuarioDTO;
import com.scp.api.DTO.UsuarioRequestDTO;
import com.scp.api.Service.UsuarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class UsuarioControllerTest {

    private final UsuarioService usuarioService = mock(UsuarioService.class);
    private MockMvc mockMvc;

    @BeforeEach
    void configurar() {
        mockMvc = MockMvcBuilders.standaloneSetup(new UsuarioController(usuarioService))
                .setControllerAdvice(new ManejadorErrores())
                .build();
    }

    @Test
    void getListaLosUsuarios() throws Exception {
        when(usuarioService.obtenerTodos()).thenReturn(List.of(usuarioDTO()));

        mockMvc.perform(get("/api/v2/usuarios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].correo").value("ana@scp.cl"))
                .andExpect(jsonPath("$[0].clave").doesNotExist());
    }

    @Test
    void postRegistraUnUsuarioYDevuelve201() throws Exception {
        when(usuarioService.guardar(any(UsuarioRequestDTO.class))).thenReturn(usuarioDTO());

        mockMvc.perform(post("/api/v2/usuarios")
                        .contentType("application/json")
                        .content("""
                                { "nombre": "Ana", "correo": "ana@scp.cl", "clave": "clave123" }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombre").value("Ana"));
    }

    @Test
    void postConCorreoInvalidoYClaveCortaDevuelve400() throws Exception {
        mockMvc.perform(post("/api/v2/usuarios")
                        .contentType("application/json")
                        .content("""
                                { "nombre": "Ana", "correo": "no-es-correo", "clave": "123" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.correo").isNotEmpty())
                .andExpect(jsonPath("$.campos.clave").isNotEmpty());

        verifyNoInteractions(usuarioService);
    }

    @Test
    void postConCorreoRepetidoDevuelve409() throws Exception {
        when(usuarioService.guardar(any(UsuarioRequestDTO.class))).thenThrow(
                new ResponseStatusException(HttpStatus.CONFLICT, "El correo ya está registrado"));

        mockMvc.perform(post("/api/v2/usuarios")
                        .contentType("application/json")
                        .content("""
                                { "nombre": "Ana", "correo": "ana@scp.cl", "clave": "clave123" }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("El correo ya está registrado"));
    }

    @Test
    void loginCorrectoDevuelveElToken() throws Exception {
        LoginResponseDTO respuesta = new LoginResponseDTO();
        respuesta.setToken("token-de-prueba");
        respuesta.setId(1);
        respuesta.setNombre("Ana");
        respuesta.setCorreo("ana@scp.cl");
        respuesta.setRol("admin");

        when(usuarioService.iniciarSesion(any(LoginRequestDTO.class))).thenReturn(respuesta);

        mockMvc.perform(post("/api/v2/usuarios/login")
                        .contentType("application/json")
                        .content("""
                                { "usuario": "ana", "clave": "clave123" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("token-de-prueba"))
                .andExpect(jsonPath("$.rol").value("admin"));
    }

    @Test
    void loginIncorrectoDevuelve401() throws Exception {
        when(usuarioService.iniciarSesion(any(LoginRequestDTO.class))).thenThrow(
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario o contraseña incorrectos"));

        mockMvc.perform(post("/api/v2/usuarios/login")
                        .contentType("application/json")
                        .content("""
                                { "usuario": "ana", "clave": "mala" }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Usuario o contraseña incorrectos"));
    }

    @Test
    void loginSinClaveDevuelve400() throws Exception {
        mockMvc.perform(post("/api/v2/usuarios/login")
                        .contentType("application/json")
                        .content("""
                                { "usuario": "ana", "clave": "" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.clave").isNotEmpty());

        verifyNoInteractions(usuarioService);
    }

    @Test
    void deleteEliminaUnUsuarioYDevuelve204() throws Exception {
        mockMvc.perform(delete("/api/v2/usuarios/1"))
                .andExpect(status().isNoContent());

        verify(usuarioService).eliminar(1);
    }

    private UsuarioDTO usuarioDTO() {
        UsuarioDTO dto = new UsuarioDTO();
        dto.setId(1);
        dto.setNombre("Ana");
        dto.setCorreo("ana@scp.cl");
        dto.setRol("usuario");
        return dto;
    }
}