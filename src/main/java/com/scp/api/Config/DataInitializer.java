package com.scp.api.Config;

import com.scp.api.Model.Scp;
import com.scp.api.Model.SitioContencion;
import com.scp.api.Model.Usuario;
import com.scp.api.Repository.RepositoryScp;
import com.scp.api.Repository.RepositorySitioContencion;
import com.scp.api.Repository.RepositoryUsuario;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@Configuration
public class DataInitializer {

    @Value("${app.seed.admin-clave:}")
    private String claveAdmin;

    @Value("${app.seed.usuario-clave:}")
    private String claveUsuario;

    @Bean
    public CommandLineRunner cargarDatosIniciales(
            RepositoryScp scpRepository,
            RepositorySitioContencion sitioRepository,
            RepositoryUsuario usuarioRepository) {
        return args -> {
            SitioContencion sitio19 = obtenerOCrearSitio(
                    sitioRepository, "Sitio-19", "Zona de almacenamiento principal", 500);
            SitioContencion sitio17 = obtenerOCrearSitio(
                    sitioRepository, "Sitio-17", "Zona de artefactos de baja peligrosidad", 250);
            obtenerOCrearSitio(
                    sitioRepository, "Sitio-64", "Bóveda de alta seguridad", 50);

            if (scpRepository.count() == 0) {
                cargarScps(scpRepository, sitio19, sitio17);
            }

            BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
            crearUsuarioSiNoExiste(usuarioRepository, encoder, "admin", "admin@scp.cl", claveAdmin, "admin");
            crearUsuarioSiNoExiste(usuarioRepository, encoder, "usuario", "usuario@scp.cl", claveUsuario, "usuario");
        };
    }

    private SitioContencion obtenerOCrearSitio(
            RepositorySitioContencion sitioRepository,
            String nombre,
            String ubicacion,
            int capacidad) {
        return sitioRepository.findAll().stream()
                .filter(sitio -> nombre.equals(sitio.getNombre()))
                .findFirst()
                .orElseGet(() -> sitioRepository.save(
                        new SitioContencion(null, nombre, ubicacion, capacidad)));
    }

    private void cargarScps(
            RepositoryScp scpRepository,
            SitioContencion sitio19,
            SitioContencion sitio17) {
        scpRepository.saveAll(List.of(
                new Scp(null, "SCP-262", "Un abrigo de muchos usos.", "Safe", 12, 45000, null, sitio17),
                new Scp(null, "SCP-268", "Gorra de negligencia.", "Safe", 25, 32000, null, sitio17),
                new Scp(null, "SCP-311", "Guantes tácticos.", "Safe", 18, 28000, null, sitio17),
                new Scp(null, "SCP-362", "Una camiseta cool.", "Euclid", 14, 19000, null, sitio17),
                new Scp(null, "SCP-294", "Una máquina de café única.", "Euclid", 3, 850000, null, sitio19),
                new Scp(null, "SCP-914", "Una máquina de sueños.", "Safe", 2, 2500000, null, sitio19)
        ));
    }

    private void crearUsuarioSiNoExiste(
            RepositoryUsuario usuarioRepository,
            BCryptPasswordEncoder encoder,
            String nombre,
            String correo,
            String clave,
            String rol) {
        if (clave == null || clave.isBlank() || usuarioRepository.existsByCorreo(correo)) {
            return;
        }

        usuarioRepository.save(new Usuario(null, nombre, correo, encoder.encode(clave), rol));
    }
}