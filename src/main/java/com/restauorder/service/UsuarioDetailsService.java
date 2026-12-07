package com.restauorder.service;

import com.restauorder.repository.UsuarioRepository;
import java.util.ArrayList;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UsuarioDetailsService implements UserDetailsService {
    private final UsuarioRepository usuarios;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String correo) {
        var cuenta = usuarios.findOneByCorreo(correo.trim())
                .orElseThrow(() -> new UsernameNotFoundException("Cuenta no encontrada"));
        var rol = cuenta.getRol();
        var permisos = new ArrayList<SimpleGrantedAuthority>();
        permisos.add(new SimpleGrantedAuthority("ROLE_" + rol.getCodigo()));
        rol.getPermisos().forEach(p -> permisos.add(new SimpleGrantedAuthority(p.getCodigo())));
        boolean activa = cuenta.isActivo()
                && (cuenta.getEmpleado() == null || cuenta.getEmpleado().isActivo());
        return User.withUsername(cuenta.getCorreo()).password(cuenta.getContrasena())
                .disabled(!activa).authorities(permisos).build();
    }
}
