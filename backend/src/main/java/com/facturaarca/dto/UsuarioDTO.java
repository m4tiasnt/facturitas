package com.facturaarca.dto;

import com.facturaarca.entities.Usuario;
import com.facturaarca.enums.RolUsuario;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UsuarioDTO {
    private Long id;
    private String usuario;
    private String nombre;
    private String apellido;
    private String email;
    private RolUsuario rol;
    private boolean activo;

    public static UsuarioDTO from(Usuario u) {
        return UsuarioDTO.builder()
                .id(u.getId())
                .usuario(u.getUsuario())
                .nombre(u.getNombre())
                .apellido(u.getApellido())
                .email(u.getEmail())
                .rol(u.getRol())
                .activo(u.isActivo())
                .build();
    }
}
