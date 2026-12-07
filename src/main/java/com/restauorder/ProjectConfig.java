package com.restauorder;

import com.restauorder.controller.EmpresaController.EmpresaContextInterceptor;
import com.restauorder.service.EmpresaService;
import jakarta.servlet.DispatcherType;
import java.util.Locale;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.LocaleChangeInterceptor;
import org.springframework.web.servlet.i18n.SessionLocaleResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class ProjectConfig implements WebMvcConfigurer {

    private final EmpresaService empresaService;

    public ProjectConfig(EmpresaService empresaService) {
        this.empresaService = empresaService;
    }

    @Bean
    LocaleResolver localeResolver() {
        var resolver = new SessionLocaleResolver();
        resolver.setDefaultLocale(Locale.forLanguageTag("es"));
        return resolver;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        var idioma = new LocaleChangeInterceptor() {
            @Override
            protected Locale parseLocaleValue(String valor) {
                if (!"es".equals(valor) && !"en".equals(valor)) {
                    throw new IllegalArgumentException("Unsupported language");
                }
                return Locale.forLanguageTag(valor);
            }
        };
        idioma.setParamName("lang");
        idioma.setHttpMethods("GET");
        idioma.setIgnoreInvalidLocale(true);
        registry.addInterceptor(idioma);
        registry.addInterceptor(new EmpresaContextInterceptor(empresaService))
                .addPathPatterns("/**")
                .excludePathPatterns(
                        "/", "/login", "/logout", "/error",
                        "/css/**", "/js/**", "/img/**", "/webjars/**",
                        "/empresa/**",
                        "/administrador/seleccionar-empresa",
                        "/administrador/empresa/seleccionar",
                        "/gerente/seleccionar-sucursal",
                        "/gerente/sucursal/seleccionar"
                );
    }

    @Bean
    BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SecurityFilterChain seguridad(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(reglas -> reglas
                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                .requestMatchers(HttpMethod.GET, "/", "/login", "/css/**", "/img/**", "/js/**", "/webjars/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/catalogo/imagenes/**").hasAnyAuthority("MENU", "COCINA", "ADMINISTRAR", "ROLE_ADMIN", "ROLE_GERENTE")
                .requestMatchers("/inicio").authenticated()
                .requestMatchers("/administrador/**").hasRole("ADMIN")
                .requestMatchers("/gerente/**").hasRole("GERENTE")
                .requestMatchers("/empresa/**").hasRole("ADMIN")
                .requestMatchers("/cajero/**").hasAnyAuthority("ROLE_CAJERO", "ROLE_ADMIN", "ROLE_GERENTE")
                .requestMatchers("/mesero/**").hasAnyAuthority("ROLE_MESERO", "ROLE_ADMIN", "ROLE_GERENTE")
                .requestMatchers(HttpMethod.POST, "/menu/pedido/guardar").hasAnyAuthority("MENU", "ROLE_ADMIN")
                .requestMatchers(HttpMethod.GET, "/menu", "/menu/", "/menu/menu", "/menu/mis-pedidos").hasAnyAuthority("MENU", "ROLE_ADMIN")
                .requestMatchers("/cocina/**").hasAnyAuthority("COCINA", "ROLE_ADMIN", "ROLE_GERENTE")
                .requestMatchers("/mantenimiento/estado", "/mantenimiento/rendimiento").hasAnyRole("ADMIN", "GERENTE")
                .requestMatchers("/mantenimiento/**").hasAnyAuthority("MANTENIMIENTO", "ROLE_MANTENIMIENTO", "ROLE_ADMIN", "ROLE_GERENTE")
                .requestMatchers(HttpMethod.GET, "/pedido/listado").hasAnyAuthority("PEDIDO_CONSULTAR", "ADMINISTRAR", "ROLE_ADMIN", "ROLE_MESERO", "ROLE_CAJERO", "ROLE_GERENTE")
                .requestMatchers(HttpMethod.GET, "/pedido/nuevo").hasAnyAuthority("PEDIDO_TOMAR", "ROLE_ADMIN", "ROLE_MESERO", "ROLE_GERENTE")
                .requestMatchers(HttpMethod.POST, "/pedido/guardar", "/pedido/cambiarEstado", "/pedido/cancelar").hasAnyAuthority("PEDIDO_TOMAR", "ROLE_ADMIN", "ROLE_MESERO", "ROLE_GERENTE")
                .requestMatchers(HttpMethod.GET, "/mesa/listado").hasAnyAuthority("MESA_CONSULTAR", "ADMINISTRAR", "ROLE_ADMIN", "ROLE_MESERO", "ROLE_GERENTE")
                .requestMatchers(HttpMethod.POST, "/mesa/cambiarEstado").hasAnyAuthority("MESA_ESTADO", "ADMINISTRAR", "ROLE_ADMIN", "ROLE_MESERO", "ROLE_GERENTE")
                .requestMatchers("/pago/**", "/factura/**").hasAnyAuthority("COBRAR", "ADMINISTRAR", "ROLE_ADMIN", "ROLE_CAJERO", "ROLE_GERENTE")
                .requestMatchers("/categoria/**", "/cliente/**", "/compra/**", "/empleado/**", "/inventario/**", "/mesa/**", "/movimientoInventario/**", "/pedido/**", "/producto/**", "/proveedor/**", "/sucursal/**", "/usuario/**").hasAnyAuthority("ADMINISTRAR", "ROLE_ADMIN", "ROLE_GERENTE")
                .anyRequest().denyAll())
            .formLogin(login -> login.loginPage("/login")
                    .usernameParameter("correo").passwordParameter("contrasena")
                    .defaultSuccessUrl("/inicio", true).permitAll())
            .logout(salida -> salida.logoutSuccessUrl("/login?logout"));
        return http.build();
    }
}
