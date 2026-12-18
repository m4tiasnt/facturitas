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
    private Long puntoVentaDefaultId;
    private Long listaPrecioDefaultId;

    public UsuarioDTO(Long id, String usuario, String nombre, String apellido,
                      String email, RolUsuario rol, boolean activo) {
        this(id, usuario, nombre, apellido, email, rol, activo, null, null);
    }

    public static UsuarioDTO from(Usuario u) {
        return UsuarioDTO.builder()
                .id(u.getId())
                .usuario(u.getUsuario())
                .nombre(u.getNombre())
                .apellido(u.getApellido())
                .email(u.getEmail())
                .rol(u.getRol())
                .activo(u.isActivo())
                .puntoVentaDefaultId(u.getPuntoVentaDefault() != null ? u.getPuntoVentaDefault().getId() : null)
                .listaPrecioDefaultId(u.getListaPrecioDefault() != null ? u.getListaPrecioDefault().getId() : null)
                .build();
    }
}
