package com.facturaarca.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

import java.io.IOException;

/**
 * Sirve la SPA compilada de React desde classpath:/static/ en despliegues de contenedor único
 * (como Railway), reenviando rutas cliente a index.html sin interferir con /api, /actuator ni Swagger.
 */
@Configuration
public class SpaWebMvcConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/**")
                .addResourceLocations("classpath:/static/")
                .resourceChain(true)
                .addResolver(new PathResourceResolver() {
                    @Override
                    protected Resource getResource(String resourcePath, Resource location) throws IOException {
                        Resource requested = location.createRelative(resourcePath);
                        if (requested.exists() && requested.isReadable()) {
                            return requested;
                        }
                        if (esRutaBackend(resourcePath)) {
                            return null;
                        }
                        Resource index = new ClassPathResource("/static/index.html");
                        return index.exists() ? index : null;
                    }
                });
    }

    private static boolean esRutaBackend(String resourcePath) {
        if (resourcePath == null) {
            return false;
        }
        String normalized = resourcePath.startsWith("/") ? resourcePath.substring(1) : resourcePath;
        return normalized.equals("api") || normalized.startsWith("api/")
                || normalized.equals("actuator") || normalized.startsWith("actuator/")
                || normalized.equals("swagger-ui") || normalized.startsWith("swagger-ui/")
                || normalized.equals("swagger-ui.html")
                || normalized.equals("v3") || normalized.startsWith("v3/");
    }
}
