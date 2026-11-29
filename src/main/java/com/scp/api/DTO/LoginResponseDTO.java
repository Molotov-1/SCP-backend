package com.scp.api.DTO;

import lombok.Data;

@Data
public class LoginResponseDTO {
    private String token;
    private Integer id;
    private String nombre;
    private String correo;
    private String rol;
}