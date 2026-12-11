package com.scp.api.Service;

import com.scp.api.DTO.ScpDTO;
import com.scp.api.Model.Scp;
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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ScpServiceTest {

    @Mock
    private RepositoryScp scpRepository;

    @Mock
    private RepositorySitioContencion sitioRepository;

    @InjectMocks
    private ScpService scpService;

    @Test
    void obtenerTodosConvierteCadaScpAlDTOConSuSitio() {
        Scp conSitio = scpExistente();
        conSitio.setSitio(sitio(1, 100));
        Scp sinSitio = new Scp(2, "SCP-268", "Gorra", "Safe", 3, 500, null, null);

        when(scpRepository.findAll()).thenReturn(List.of(conSitio, sinSitio));

        List<ScpDTO> resultado = scpService.obtenerTodos();

        assertEquals(2, resultado.size());
        assertEquals(1, resultado.get(0).getSitioId());
        assertEquals("Sitio-1", resultado.get(0).getSitioNombre());
        assertEquals("Ubicacion 1", resultado.get(0).getSitioUbicacion());
        assertNull(resultado.get(1).getSitioId());
        assertNull(resultado.get(1).getSitioNombre());
    }

    @Test
    void buscarPorIDDevuelveElScp() {
        when(scpRepository.findById(1)).thenReturn(Optional.of(scpExistente()));

        ScpDTO resultado = scpService.buscarPorID(1);

        assertEquals(1, resultado.getId());
        assertEquals("SCP original", resultado.getNombre());
    }

    @Test
    void buscarPorIDInexistenteDevuelve404() {
        when(scpRepository.findById(99)).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> scpService.buscarPorID(99));

        assertEquals(404, error.getStatusCode().value());
    }

    @Test
    void guardarSinSitioGuardaElScpSinConsultarSitios() {
        Scp nuevo = new Scp(null, "SCP-173", "Estatua", "Euclid", 4, 900, null, null);

        when(scpRepository.save(nuevo)).thenReturn(nuevo);

        ScpDTO resultado = scpService.guardar(nuevo);

        assertEquals("SCP-173", resultado.getNombre());
        assertNull(resultado.getSitioId());
        verifyNoInteractions(sitioRepository);
    }

    @Test
    void guardarConSitioAsignaElSitioGuardadoEnLaBaseDeDatos() {
        Scp nuevo = new Scp(null, "SCP-173", "Estatua", "Euclid", 30, 900, null, sitio(1, null));

        when(sitioRepository.findById(1)).thenReturn(Optional.of(sitio(1, 100)));
        when(scpRepository.sumarStockPorSitio(1, -1)).thenReturn(20L);
        when(scpRepository.save(nuevo)).thenReturn(nuevo);

        ScpDTO resultado = scpService.guardar(nuevo);

        assertEquals(1, resultado.getSitioId());
        assertEquals("Sitio-1", resultado.getSitioNombre());
        verify(scpRepository).save(nuevo);
    }

    @Test
    void guardarConSitioSinCapacidadDevuelve409() {
        Scp nuevo = new Scp(null, "SCP-173", "Estatua", "Euclid", 20, 900, null, sitio(1, null));

        when(sitioRepository.findById(1)).thenReturn(Optional.of(sitio(1, 100)));
        when(scpRepository.sumarStockPorSitio(1, -1)).thenReturn(90L);

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> scpService.guardar(nuevo));

        assertEquals(409, error.getStatusCode().value());
        verify(scpRepository, never()).save(any());
    }

    @Test
    void guardarConSitioInexistenteDevuelve404() {
        Scp nuevo = new Scp(null, "SCP-173", "Estatua", "Euclid", 1, 900, null, sitio(5, null));

        when(sitioRepository.findById(5)).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> scpService.guardar(nuevo));

        assertEquals(404, error.getStatusCode().value());
        verify(scpRepository, never()).save(any());
    }

    @Test
    void actualizarGuardaLosCamposActualizados() {
        Scp existente = scpExistente();

        Scp datos = new Scp();
        datos.setNombre("SCP actualizado");
        datos.setDescripcion("Nueva descripcion");
        datos.setCategoria("Euclid");
        datos.setStock(8);
        datos.setPrecio(1500);
        datos.setImagen(null);

        when(scpRepository.findById(1)).thenReturn(Optional.of(existente));
        when(scpRepository.save(existente)).thenReturn(existente);

        ScpDTO resultado = scpService.actualizar(1, datos);

        assertEquals("SCP actualizado", resultado.getNombre());
        assertEquals("Nueva descripcion", resultado.getDescripcion());
        assertEquals("Euclid", resultado.getCategoria());
        assertEquals(8, resultado.getStock());
        assertEquals(1500, resultado.getPrecio());
        verify(scpRepository).save(existente);
    }

    @Test
    void actualizarInexistenteDevuelve404() {
        when(scpRepository.findById(99)).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> scpService.actualizar(99, new Scp()));

        assertEquals(404, error.getStatusCode().value());
    }

    @Test
    void actualizarConSitioNoCuentaElStockDelPropioScp() {
        Scp existente = scpExistente();

        Scp datos = new Scp();
        datos.setNombre("SCP original");
        datos.setDescripcion("Descripcion original");
        datos.setCategoria("Safe");
        datos.setStock(40);
        datos.setPrecio(1000);
        datos.setSitio(sitio(1, null));

        when(scpRepository.findById(1)).thenReturn(Optional.of(existente));
        when(sitioRepository.findById(1)).thenReturn(Optional.of(sitio(1, 50)));
        when(scpRepository.sumarStockPorSitio(1, 1)).thenReturn(10L);
        when(scpRepository.save(existente)).thenReturn(existente);

        ScpDTO resultado = scpService.actualizar(1, datos);

        assertEquals(1, resultado.getSitioId());
        assertEquals(40, resultado.getStock());
    }

    @Test
    void actualizarSinSitioQuitaElSitioAsignado() {
        Scp existente = scpExistente();
        existente.setSitio(sitio(1, 100));

        Scp datos = new Scp();
        datos.setNombre("SCP original");
        datos.setDescripcion("Descripcion original");
        datos.setCategoria("Safe");
        datos.setStock(5);
        datos.setPrecio(1000);

        when(scpRepository.findById(1)).thenReturn(Optional.of(existente));
        when(scpRepository.save(existente)).thenReturn(existente);

        ScpDTO resultado = scpService.actualizar(1, datos);

        assertNull(resultado.getSitioId());
        verifyNoInteractions(sitioRepository);
    }

    @Test
    void actualizarStockSumaLaCantidadIndicada() {
        Scp existente = scpExistente();

        when(scpRepository.findById(1)).thenReturn(Optional.of(existente));
        when(scpRepository.save(existente)).thenReturn(existente);

        ScpDTO resultado = scpService.actualizarStock(1, 3);

        assertEquals(8, resultado.getStock());
    }

    @Test
    void actualizarStockNoPermiteUnValorNegativo() {
        Scp existente = scpExistente();
        existente.setStock(2);

        when(scpRepository.findById(1)).thenReturn(Optional.of(existente));
        when(scpRepository.save(existente)).thenReturn(existente);

        ScpDTO resultado = scpService.actualizarStock(1, -5);

        assertEquals(0, resultado.getStock());
        verify(scpRepository).save(existente);
    }

    @Test
    void actualizarStockConSitioSinCapacidadDevuelve409() {
        Scp existente = scpExistente();
        existente.setSitio(sitio(1, 10));

        when(scpRepository.findById(1)).thenReturn(Optional.of(existente));
        when(scpRepository.sumarStockPorSitio(1, 1)).thenReturn(8L);

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> scpService.actualizarStock(1, 5));

        assertEquals(409, error.getStatusCode().value());
        verify(scpRepository, never()).save(any());
    }

    @Test
    void restarStockNoValidaLaCapacidadDelSitio() {
        Scp existente = scpExistente();
        existente.setSitio(sitio(1, 10));

        when(scpRepository.findById(1)).thenReturn(Optional.of(existente));
        when(scpRepository.save(existente)).thenReturn(existente);

        ScpDTO resultado = scpService.actualizarStock(1, -2);

        assertEquals(3, resultado.getStock());
        verify(scpRepository, never()).sumarStockPorSitio(any(), any());
    }

    @Test
    void comprarDescuentaUnaUnidadPorDefecto() {
        Scp existente = scpExistente();

        when(scpRepository.findById(1)).thenReturn(Optional.of(existente));
        when(scpRepository.save(existente)).thenReturn(existente);

        ScpDTO resultado = scpService.comprar(1);

        assertEquals(4, resultado.getStock());
    }

    @Test
    void comprarDescuentaLaCantidadIndicada() {
        Scp existente = scpExistente();

        when(scpRepository.findById(1)).thenReturn(Optional.of(existente));
        when(scpRepository.save(existente)).thenReturn(existente);

        ScpDTO resultado = scpService.comprar(1, 3);

        assertEquals(2, resultado.getStock());
    }

    @Test
    void comprarPermiteLlevarseTodoElStock() {
        Scp existente = scpExistente();

        when(scpRepository.findById(1)).thenReturn(Optional.of(existente));
        when(scpRepository.save(existente)).thenReturn(existente);

        ScpDTO resultado = scpService.comprar(1, 5);

        assertEquals(0, resultado.getStock());
    }

    @Test
    void comprarMasDeLoDisponibleDevuelve409YNoGuarda() {
        Scp existente = scpExistente();

        when(scpRepository.findById(1)).thenReturn(Optional.of(existente));

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> scpService.comprar(1, 6));

        assertEquals(409, error.getStatusCode().value());
        assertEquals(5, existente.getStock());
        verify(scpRepository, never()).save(any());
    }

    @Test
    void comprarConCantidadMenorAUnoDevuelve400() {
        ResponseStatusException cero = assertThrows(
                ResponseStatusException.class,
                () -> scpService.comprar(1, 0));
        ResponseStatusException nula = assertThrows(
                ResponseStatusException.class,
                () -> scpService.comprar(1, null));

        assertEquals(400, cero.getStatusCode().value());
        assertEquals(400, nula.getStatusCode().value());
        verifyNoInteractions(scpRepository);
    }

    @Test
    void comprarUnScpInexistenteDevuelve404() {
        when(scpRepository.findById(99)).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> scpService.comprar(99));

        assertEquals(404, error.getStatusCode().value());
    }

    @Test
    void eliminarBorraElScpExistente() {
        when(scpRepository.existsById(1)).thenReturn(true);

        scpService.eliminar(1);

        verify(scpRepository).deleteById(1);
    }

    @Test
    void eliminarUnScpInexistenteDevuelve404() {
        when(scpRepository.existsById(99)).thenReturn(false);

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> scpService.eliminar(99));

        assertEquals(404, error.getStatusCode().value());
        verify(scpRepository, never()).deleteById(any());
    }

    private Scp scpExistente() {
        return new Scp(1, "SCP original", "Descripcion original", "Safe", 5, 1000, null, null);
    }

    private SitioContencion sitio(Integer id, Integer capacidad) {
        return new SitioContencion(id, "Sitio-" + id, "Ubicacion " + id, capacidad);
    }
}