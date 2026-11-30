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
            if (scpRepository.count() == 0) {
                cargarScps(scpRepository, sitioRepository);
            }

            BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
            crearUsuarioSiNoExiste(usuarioRepository, encoder, "admin", "admin@scp.cl", claveAdmin, "admin");
            crearUsuarioSiNoExiste(usuarioRepository, encoder, "usuario", "usuario@scp.cl", claveUsuario, "usuario");
        };
    }

    private void cargarScps(RepositoryScp scpRepository, RepositorySitioContencion sitioRepository) {
        SitioContencion sitioA = sitioRepository.save(
                new SitioContencion(null, "Sitio-19", "Zona de almacenamiento principal", 500));
        SitioContencion sitioB = sitioRepository.save(
                new SitioContencion(null, "Sitio-17", "Zona de artefactos de baja peligrosidad", 250));

        scpRepository.saveAll(List.of(
                new Scp(null, "SCP-262", "Un abrigo de muchos usos.", "Safe", 12, 45000, null, sitioB),
                new Scp(null, "SCP-268", "Gorra de negligencia.", "Safe", 25, 32000, null, sitioB),
                new Scp(null, "SCP-311", "Guantes tácticos.", "Safe", 18, 28000, null, sitioB),
                new Scp(null, "SCP-362", "Una camiseta cool.", "Euclid", 14, 19000, null, sitioB),
                new Scp(null, "SCP-294", "Una máquina de café única.", "Euclid", 3, 850000, null, sitioA),
                new Scp(null, "SCP-914", "Una máquina de sueños.", "Safe", 2, 2500000, null, sitioA)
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