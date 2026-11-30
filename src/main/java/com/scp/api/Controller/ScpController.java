package com.scp.api.Controller;

import com.scp.api.DTO.ActualizarStockRequest;
import com.scp.api.DTO.ScpDTO;
import com.scp.api.Model.Scp;
import com.scp.api.Service.ScpService;
import com.scp.api.Service.ImgBBService;

import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/scps")
@Tag(name = "SCP", description = "Operaciones del catálogo de SCP")
public class ScpController {

    @Autowired
    private ScpService scpService;

    @Autowired
    private ImgBBService imgBBService;

    @GetMapping
    @Operation(summary = "Listar SCP", description = "Obtiene todos los SCP del catálogo.")
    @ApiResponse(responseCode = "200", description = "Lista de SCP obtenida correctamente")
    public ResponseEntity<List<ScpDTO>> obtenerTodos() {
        return ResponseEntity.ok(scpService.obtenerTodos());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar un SCP", description = "Obtiene un SCP por su identificador.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "SCP encontrado"),
            @ApiResponse(responseCode = "404", description = "No existe un SCP con ese ID")
    })
    public ResponseEntity<ScpDTO> buscarPorID(@PathVariable Integer id) {
        return ResponseEntity.ok(scpService.buscarPorID(id));
    }

    @PostMapping
    @Operation(summary = "Crear un SCP", description = "Agrega un SCP al catálogo.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "SCP creado"),
            @ApiResponse(responseCode = "400", description = "El cuerpo contiene datos inválidos")
    })
    public ResponseEntity<ScpDTO> guardar(@Valid @RequestBody Scp nuevoScp) {
        ScpDTO scpGuardado = scpService.guardar(nuevoScp);
        return new ResponseEntity<>(scpGuardado, HttpStatus.CREATED);
    }

    @PostMapping(value = "/imagenes", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, String>> subirImagen(
            @RequestParam("imagen") MultipartFile imagen) {

        if (imagen.isEmpty() || imagen.getContentType() == null
                || !imagen.getContentType().startsWith("image/")) {
            return ResponseEntity.badRequest().build();
        }

        String url = imgBBService.subirImagen(imagen);

        return ResponseEntity.ok(Map.of("url", url));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar un SCP", description = "Reemplaza los datos de un SCP existente.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "SCP actualizado"),
            @ApiResponse(responseCode = "400", description = "El cuerpo contiene datos inválidos"),
            @ApiResponse(responseCode = "404", description = "No existe un SCP con ese ID")
    })
    public ResponseEntity<ScpDTO> actualizar(
            @PathVariable Integer id,
            @Valid @RequestBody Scp scpActualizado) {
        return ResponseEntity.ok(scpService.actualizar(id, scpActualizado));
    }

    @PatchMapping("/{id}/stock")
    @Operation(
            summary = "Actualizar el stock",
            description = "Suma la cantidad indicada al stock actual.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Stock actualizado"),
            @ApiResponse(responseCode = "400", description = "Falta el campo cantidad"),
            @ApiResponse(responseCode = "404", description = "No existe un SCP con ese ID")
    })
    public ResponseEntity<ScpDTO> actualizarStock(
            @PathVariable Integer id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Cantidad que se suma al stock actual.",
                    required = true,
                    content = @Content(schema = @Schema(implementation = ActualizarStockRequest.class)))
            @RequestBody ActualizarStockRequest body) {

        Integer cantidad = body.cantidad();

        if (cantidad == null) {
            return ResponseEntity.badRequest().build();
        }

        return ResponseEntity.ok(scpService.actualizarStock(id, cantidad));
    }

    @PostMapping("/{id}/comprar")
    @Operation(
            summary = "Comprar un SCP",
            description = "Realiza una compra y descuenta del stock la cantidad indicada (1 por defecto).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Compra realizada correctamente"),
            @ApiResponse(responseCode = "400", description = "La cantidad debe ser al menos 1"),
            @ApiResponse(responseCode = "404", description = "SCP no encontrado"),
            @ApiResponse(responseCode = "409", description = "No hay stock disponible")
    })
    public ResponseEntity<ScpDTO> comprar(
            @PathVariable Integer id,
            @RequestParam(defaultValue = "1") Integer cantidad) {
        return ResponseEntity.ok(scpService.comprar(id, cantidad));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar un SCP", description = "Elimina un SCP del catálogo.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "SCP eliminado"),
            @ApiResponse(responseCode = "404", description = "No existe un SCP con ese ID")
    })
    public ResponseEntity<Void> eliminar(@PathVariable Integer id) {
        scpService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}