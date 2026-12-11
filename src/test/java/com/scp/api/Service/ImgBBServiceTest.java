package com.scp.api.Service;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImgBBServiceTest {

    @Test
    void unaImagenNulaSeRechaza() {
        ImgBBService servicio = crearServicio("clave-de-prueba");

        RuntimeException error = assertThrows(
                RuntimeException.class,
                () -> servicio.subirImagen(null));

        assertTrue(error.getMessage().contains("La imagen está vacía"));
    }

    @Test
    void unaImagenVaciaSeRechaza() {
        ImgBBService servicio = crearServicio("clave-de-prueba");
        MockMultipartFile vacia = new MockMultipartFile("imagen", "vacia.png", "image/png", new byte[0]);

        RuntimeException error = assertThrows(
                RuntimeException.class,
                () -> servicio.subirImagen(vacia));

        assertTrue(error.getMessage().contains("La imagen está vacía"));
    }

    @Test
    void sinApiKeyConfiguradaSeRechazaAntesDeLlamarAImgBB() {
        ImgBBService servicio = crearServicio("");
        MockMultipartFile imagen = new MockMultipartFile(
                "imagen", "scp.png", "image/png", new byte[] {1, 2, 3});

        RuntimeException error = assertThrows(
                RuntimeException.class,
                () -> servicio.subirImagen(imagen));

        assertTrue(error.getMessage().contains("no está configurada"));
    }

    private ImgBBService crearServicio(String apiKey) {
        ImgBBService servicio = new ImgBBService();
        ReflectionTestUtils.setField(servicio, "apiKey", apiKey);
        return servicio;
    }
}