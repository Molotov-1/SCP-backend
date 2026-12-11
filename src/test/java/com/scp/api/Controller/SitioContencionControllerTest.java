package com.scp.api.Controller;

import com.scp.api.Config.ManejadorErrores;
import com.scp.api.DTO.SitioContencionDTO;
import com.scp.api.Service.SitioContencionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SitioContencionControllerTest {

    private final SitioContencionService sitioService = mock(SitioContencionService.class);
    private MockMvc mockMvc;

    @BeforeEach
    void configurar() {
        mockMvc = MockMvcBuilders.standaloneSetup(new SitioContencionController(sitioService))
                .setControllerAdvice(new ManejadorErrores())
                .build();
    }

    @Test
    void getListaLosSitiosConSuCapacidadRestante() throws Exception {
        when(sitioService.obtenerTodos()).thenReturn(List.of(sitioDTO(), sitioDTO()));

        mockMvc.perform(get("/api/v1/sitios-contencion"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].capacidadRestante").value(70));
    }

    @Test
    void getPorIdInexistenteDevuelve404() throws Exception {
        when(sitioService.buscarPorID(9)).thenThrow(
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Sitio de contención con ID 9 no existe"));

        mockMvc.perform(get("/api/v1/sitios-contencion/9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("Sitio de contención con ID 9 no existe"));
    }

    @Test
    void postCreaUnSitioYDevuelve201() throws Exception {
        when(sitioService.guardar(any(SitioContencionDTO.class))).thenReturn(sitioDTO());

        mockMvc.perform(post("/api/v1/sitios-contencion")
                        .contentType("application/json")
                        .content("""
                                { "nombre": "Sitio-19", "ubicacion": "Principal", "capacidad": 100 }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombre").value("Sitio-19"));
    }

    @Test
    void postConCapacidadNegativaDevuelve400() throws Exception {
        mockMvc.perform(post("/api/v1/sitios-contencion")
                        .contentType("application/json")
                        .content("""
                                { "nombre": "Sitio-19", "ubicacion": "Principal", "capacidad": -5 }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.capacidad").isNotEmpty());

        verifyNoInteractions(sitioService);
    }

    @Test
    void putActualizaUnSitio() throws Exception {
        when(sitioService.actualizar(eq(1), any(SitioContencionDTO.class))).thenReturn(sitioDTO());

        mockMvc.perform(put("/api/v1/sitios-contencion/1")
                        .contentType("application/json")
                        .content("""
                                { "nombre": "Sitio-19", "ubicacion": "Principal", "capacidad": 100 }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void deleteEliminaUnSitioYDevuelve204() throws Exception {
        mockMvc.perform(delete("/api/v1/sitios-contencion/1"))
                .andExpect(status().isNoContent());

        verify(sitioService).eliminar(1);
    }

    private SitioContencionDTO sitioDTO() {
        SitioContencionDTO dto = new SitioContencionDTO();
        dto.setId(1);
        dto.setNombre("Sitio-19");
        dto.setUbicacion("Principal");
        dto.setCapacidad(100);
        dto.setCapacidadRestante(70);
        return dto;
    }
}