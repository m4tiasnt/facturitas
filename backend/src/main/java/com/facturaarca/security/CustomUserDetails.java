package com.facturaarca.security;

import com.facturaarca.entities.Usuario;
import com.facturaarca.enums.RolUsuario;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

@Getter
public class CustomUserDetails implements UserDetails {

    private final Long id;
    private final String usuario;
    private final String clave;
    private final String nombre;
    private final String apellido;
    private final String email;
    private final RolUsuario rol;
    private final boolean activo;
    private final Long puntoVentaDefaultId;
    private final Long listaPrecioDefaultId;
    private final Collection<? extends GrantedAuthority> authorities;

    public CustomUserDetails(Usuario u) {
        this.id = u.getId();
        this.usuario = u.getUsuario();
        this.clave = u.getClave();
        this.nombre = u.getNombre();
        this.apellido = u.getApellido();
        this.email = u.getEmail();
        this.rol = u.getRol();
        this.activo = u.isActivo();
        this.puntoVentaDefaultId = u.getPuntoVentaDefault() != null ? u.getPuntoVentaDefault().getId() : null;
        this.listaPrecioDefaultId = u.getListaPrecioDefault() != null ? u.getListaPrecioDefault().getId() : null;
        this.authorities = List.of(new SimpleGrantedAuthority("ROLE_" + u.getRol().name()));
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return clave;
    }

    @Override
    public String getUsername() {
        return usuario;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return activo;
    }
}
