package com.scp.api.Service;

import com.scp.api.DTO.SitioContencionDTO;
import com.scp.api.Model.SitioContencion;
import com.scp.api.Repository.RepositoryScp;
import com.scp.api.Repository.RepositorySitioContencion;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SitioContencionServiceTest {

    @Mock
    private RepositorySitioContencion sitioRepository;

    @Mock
    private RepositoryScp scpRepository;

    @InjectMocks
    private SitioContencionService sitioService;

    @Test
    void obtenerTodosCalculaLaCapacidadRestante() {
        when(sitioRepository.findAll()).thenReturn(List.of(
                new SitioContencion(1, "Sitio-19", "Principal", 100),
                new SitioContencion(2, "Sitio-17", "Secundario", 50)));
        when(scpRepository.sumarStockPorSitio(1, -1)).thenReturn(30L);
        when(scpRepository.sumarStockPorSitio(2, -1)).thenReturn(0L);

        List<SitioContencionDTO> resultado = sitioService.obtenerTodos();

        assertEquals(2, resultado.size());
        assertEquals(70, resultado.get(0).getCapacidadRestante());
        assertEquals(50, resultado.get(1).getCapacidadRestante());
    }

    @Test
    void laCapacidadRestanteNuncaEsNegativa() {
        when(sitioRepository.findById(1)).thenReturn(
                Optional.of(new SitioContencion(1, "Sitio-19", "Principal", 10)));
        when(scpRepository.sumarStockPorSitio(1, -1)).thenReturn(25L);

        SitioContencionDTO resultado = sitioService.buscarPorID(1);

        assertEquals(0, resultado.getCapacidadRestante());
    }

    @Test
    void sinStockUsadoLaCapacidadRestanteEsLaCapacidadTotal() {
        when(sitioRepository.findById(1)).thenReturn(
                Optional.of(new SitioContencion(1, "Sitio-19", "Principal", 80)));
        when(scpRepository.sumarStockPorSitio(1, -1)).thenReturn(null);

        SitioContencionDTO resultado = sitioService.buscarPorID(1);

        assertEquals(80, resultado.getCapacidadRestante());
    }

    @Test
    void buscarPorIDInexistenteDevuelve404() {
        when(sitioRepository.findById(9)).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> sitioService.buscarPorID(9));

        assertEquals(404, error.getStatusCode().value());
    }

    @Test
    void guardarCreaElSitioConLosDatosRecibidos() {
        SitioContencionDTO datos = new SitioContencionDTO();
        datos.setNombre("Sitio-64");
        datos.setUbicacion("Boveda");
        datos.setCapacidad(50);

        when(sitioRepository.save(any(SitioContencion.class))).thenAnswer(invocacion -> {
            SitioContencion guardado = invocacion.getArgument(0);
            guardado.setId(3);
            return guardado;
        });
        when(scpRepository.sumarStockPorSitio(3, -1)).thenReturn(0L);

        SitioContencionDTO resultado = sitioService.guardar(datos);

        assertEquals(3, resultado.getId());
        assertEquals("Sitio-64", resultado.getNombre());
        assertEquals("Boveda", resultado.getUbicacion());
        assertEquals(50, resultado.getCapacidad());
        assertEquals(50, resultado.getCapacidadRestante());
    }

    @Test
    void actualizarCambiaLosDatosDelSitio() {
        SitioContencion existente = new SitioContencion(1, "Sitio-19", "Principal", 100);

        SitioContencionDTO datos = new SitioContencionDTO();
        datos.setNombre("Sitio-19B");
        datos.setUbicacion("Anexo");
        datos.setCapacidad(200);

        when(sitioRepository.findById(1)).thenReturn(Optional.of(existente));
        when(sitioRepository.save(existente)).thenReturn(existente);
        when(scpRepository.sumarStockPorSitio(1, -1)).thenReturn(50L);

        SitioContencionDTO resultado = sitioService.actualizar(1, datos);

        assertEquals("Sitio-19B", resultado.getNombre());
        assertEquals("Anexo", resultado.getUbicacion());
        assertEquals(200, resultado.getCapacidad());
        assertEquals(150, resultado.getCapacidadRestante());
    }

    @Test
    void actualizarUnSitioInexistenteDevuelve404() {
        when(sitioRepository.findById(9)).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> sitioService.actualizar(9, new SitioContencionDTO()));

        assertEquals(404, error.getStatusCode().value());
        verify(sitioRepository, never()).save(any());
    }

    @Test
    void eliminarBorraElSitioExistente() {
        when(sitioRepository.existsById(1)).thenReturn(true);

        sitioService.eliminar(1);

        verify(sitioRepository).deleteById(1);
    }

    @Test
    void eliminarUnSitioInexistenteDevuelve404() {
        when(sitioRepository.existsById(9)).thenReturn(false);

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> sitioService.eliminar(9));

        assertEquals(404, error.getStatusCode().value());
        verify(sitioRepository, never()).deleteById(any());
    }
}