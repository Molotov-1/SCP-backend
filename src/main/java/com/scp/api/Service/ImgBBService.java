package com.scp.api.Service;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ImgBBService {

    @Value("${app.imgbb.api-key}")
    private String apiKey;

    private final RestClient restClient = RestClient.create();

    public String subirImagen(MultipartFile imagen) {
        try {
            MultiValueMap<String, Object> datos = new LinkedMultiValueMap<>();

            datos.add("image", new ByteArrayResource(imagen.getBytes()) {
                @Override
                public String getFilename() {
                    return imagen.getOriginalFilename();
                }
            });

            Map<String, Object> respuesta = restClient.post()
                    .uri("https://api.imgbb.com/1/upload?key=" + apiKey)
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(datos)
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() {});

            if (respuesta == null || !(respuesta.get("data") instanceof Map)) {
                throw new RuntimeException("Respuesta inválida de ImgBB");
            }

            Map<?, ?> data = (Map<?, ?>) respuesta.get("data");

            return (String) data.get("url");

        } catch (Exception e) {
            throw new RuntimeException("No se pudo subir la imagen a ImgBB", e);
        }
    }
}