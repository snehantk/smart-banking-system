package com.smartbanking.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(false)
                .maxAge(3600);
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // Serve ../frontend when running from backend/ or project root
        Path relativeFrontend = Paths.get("../frontend").toAbsolutePath().normalize();
        Path rootFrontend = Paths.get("frontend").toAbsolutePath().normalize();
        Path chosen = Files.isDirectory(relativeFrontend) ? relativeFrontend : rootFrontend;
        if (Files.isDirectory(chosen)) {
            String location = chosen.toUri().toString();
            CacheControl assetCache = CacheControl.maxAge(10, TimeUnit.MINUTES).cachePublic();
            registry.addResourceHandler("/css/**").addResourceLocations(location + "css/").setCacheControl(assetCache);
            registry.addResourceHandler("/js/**").addResourceLocations(location + "js/").setCacheControl(assetCache);
            registry.addResourceHandler("/assets/**").addResourceLocations(location + "assets/").setCacheControl(assetCache);
            registry.addResourceHandler("/**")
                    .addResourceLocations(location)
                    .setCacheControl(CacheControl.noCache());
        }
    }

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/").setViewName("forward:/index.html");
    }
}
