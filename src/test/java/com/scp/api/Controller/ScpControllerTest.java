package com.scp.api.Controller;

import com.scp.api.Config.ManejadorErrores;
import com.scp.api.DTO.ScpDTO;
import com.scp.api.Model.Scp;
import com.scp.api.Service.ImgBBService;
import com.scp.api.Service.ScpService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ScpControllerTest {

    private final ScpService scpService = mock(ScpService.class);
    private final ImgBBService imgBBService = mock(ImgBBService.class);
    private MockMvc mockMvc;

    @BeforeEach
    void configurar() {
        ScpController controller = new ScpController();
        ReflectionTestUtils.setField(controller, "scpService", scpService);
        ReflectionTestUtils.setField(controller, "imgBBService", imgBBService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new ManejadorErrores())
                .build();
    }

    @Test
    void getListaTodosLosScp() throws Exception {
        when(scpService.obtenerTodos()).thenReturn(List.of(scpDTO(), scpDTO()));

        mockMvc.perform(get("/api/v1/scps"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].nombre").value("SCP actualizado"));
    }

    @Test
    void getPorIdDevuelveElScp() throws Exception {
        when(scpService.buscarPorID(1)).thenReturn(scpDTO());

        mockMvc.perform(get("/api/v1/scps/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void getPorIdInexistenteDevuelve404ConElFormatoComun() throws Exception {
        when(scpService.buscarPorID(99))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "SCP con ID 99 no existe"));

        mockMvc.perform(get("/api/v1/scps/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.mensaje").value("SCP con ID 99 no existe"));
    }

    @Test
    void postCreaUnScpYDevuelve201() throws Exception {
        when(scpService.guardar(any(Scp.class))).thenReturn(scpDTO());

        mockMvc.perform(post("/api/v1/scps")
                        .contentType("application/json")
                        .content("""
                                {
                                  "nombre": "SCP-173",
                                  "descripcion": "Estatua",
                                  "categoria": "Euclid",
                                  "stock": 3,
                                  "precio": 900,
                                  "sitio": { "id": 1 }
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombre").value("SCP actualizado"));

        verify(scpService).guardar(any(Scp.class));
    }

    @Test
    void postConDatosInvalidosDevuelve400SinLlamarAlServicio() throws Exception {
        mockMvc.perform(post("/api/v1/scps")
                        .contentType("application/json")
                        .content("""
                                {
                                  "nombre": "A",
                                  "descripcion": "Estatua",
                                  "categoria": "Euclid",
                                  "stock": -1,
                                  "precio": 900
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.nombre").isNotEmpty())
                .andExpect(jsonPath("$.campos.stock").isNotEmpty());

        verifyNoInteractions(scpService);
    }

    @Test
    void putActualizaUnScpYDevuelveElResultado() throws Exception {
        ScpDTO actualizado = scpDTO();
        when(scpService.actualizar(eq(1), any())).thenReturn(actualizado);

        mockMvc.perform(put("/api/v1/scps/1")
                        .contentType("application/json")
                        .content("""
                                {
                                  "nombre": "SCP actualizado",
                                  "descripcion": "Nueva descripción",
                                  "categoria": "Euclid",
                                  "stock": 8,
                                  "precio": 1500
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("SCP actualizado"));
    }

    @Test
    void patchStockSinCantidadDevuelve400() throws Exception {
        mockMvc.perform(patch("/api/v1/scps/1/stock")
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(scpService);
    }

    @Test
    void patchStockConCantidadDevuelveElScpActualizado() throws Exception {
        ScpDTO actualizado = scpDTO();
        actualizado.setStock(7);
        when(scpService.actualizarStock(1, 2)).thenReturn(actualizado);

        mockMvc.perform(patch("/api/v1/scps/1/stock")
                        .contentType("application/json")
                        .content("{\"cantidad\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock").value(7));

        verify(scpService).actualizarStock(1, 2);
    }

    @Test
    void comprarSinCantidadDescuentaUnaUnidad() throws Exception {
        ScpDTO comprado = scpDTO();
        comprado.setStock(4);
        when(scpService.comprar(1, 1)).thenReturn(comprado);

        mockMvc.perform(post("/api/v1/scps/1/comprar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock").value(4));

        verify(scpService).comprar(1, 1);
    }

    @Test
    void comprarConCantidadDescuentaEsaCantidad() throws Exception {
        ScpDTO comprado = scpDTO();
        comprado.setStock(2);
        when(scpService.comprar(1, 3)).thenReturn(comprado);

        mockMvc.perform(post("/api/v1/scps/1/comprar").param("cantidad", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock").value(2));

        verify(scpService).comprar(1, 3);
    }

    @Test
    void comprarSinStockDevuelve409() throws Exception {
        when(scpService.comprar(1, 5)).thenThrow(
                new ResponseStatusException(HttpStatus.CONFLICT, "No hay stock disponible para este SCP"));

        mockMvc.perform(post("/api/v1/scps/1/comprar").param("cantidad", "5"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("No hay stock disponible para este SCP"));
    }

    @Test
    void comprarConCantidadQueNoEsNumeroDevuelve400() throws Exception {
        mockMvc.perform(post("/api/v1/scps/1/comprar").param("cantidad", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(scpService);
    }

    @Test
    void deleteEliminaUnScpYDevuelve204() throws Exception {
        mockMvc.perform(delete("/api/v1/scps/1"))
                .andExpect(status().isNoContent());

        verify(scpService).eliminar(1);
    }

    @Test
    void subirImagenValidaDevuelveLaUrl() throws Exception {
        MockMultipartFile imagen = new MockMultipartFile(
                "imagen", "scp.png", "image/png", new byte[] {1, 2, 3});
        when(imgBBService.subirImagen(any())).thenReturn("https://i.ibb.co/scp.png");

        mockMvc.perform(multipart("/api/v1/scps/imagenes").file(imagen))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value("https://i.ibb.co/scp.png"));
    }

    @Test
    void subirUnArchivoQueNoEsImagenDevuelve400() throws Exception {
        MockMultipartFile texto = new MockMultipartFile(
                "imagen", "notas.txt", "text/plain", "hola".getBytes());

        mockMvc.perform(multipart("/api/v1/scps/imagenes").file(texto))
                .andExpect(status().isBadRequest());

        verify(imgBBService, never()).subirImagen(any());
    }

    @Test
    void subirUnArchivoVacioDevuelve400() throws Exception {
        MockMultipartFile vacio = new MockMultipartFile(
                "imagen", "vacio.png", "image/png", new byte[0]);

        mockMvc.perform(multipart("/api/v1/scps/imagenes").file(vacio))
                .andExpect(status().isBadRequest());

        verify(imgBBService, never()).subirImagen(any());
    }

    private ScpDTO scpDTO() {
        ScpDTO dto = new ScpDTO();
        dto.setId(1);
        dto.setNombre("SCP actualizado");
        dto.setDescripcion("Nueva descripción");
        dto.setCategoria("Euclid");
        dto.setStock(5);
        dto.setPrecio(1500);
        return dto;
    }
}