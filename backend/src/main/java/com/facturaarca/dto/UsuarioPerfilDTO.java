package com.facturaarca.dto;

import com.facturaarca.enums.RolUsuario;
import com.facturaarca.security.CustomUserDetails;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UsuarioPerfilDTO {

    private Long id;
    private String usuario;
    private String nombre;
    private String apellido;
    private String email;
    private RolUsuario rol;
    private Long puntoVentaDefaultId;
    private Long listaPrecioDefaultId;

    public static UsuarioPerfilDTO from(CustomUserDetails details) {
        return UsuarioPerfilDTO.builder()
                .id(details.getId())
                .usuario(details.getUsuario())
                .nombre(details.getNombre())
                .apellido(details.getApellido())
                .email(details.getEmail())
                .rol(details.getRol())
                .puntoVentaDefaultId(details.getPuntoVentaDefaultId())
                .listaPrecioDefaultId(details.getListaPrecioDefaultId())
                .build();
    }
}
