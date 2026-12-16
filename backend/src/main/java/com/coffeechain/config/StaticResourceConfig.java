package com.coffeechain.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.time.Duration;

/** Phuc vu anh da upload tai GET {base-url}/** (vd /uploads/branches/xxx.jpg). */
@Configuration
public class StaticResourceConfig implements WebMvcConfigurer {

    private final Path root;
    private final String baseUrl;

    public StaticResourceConfig(@Value("${app.upload.dir:./uploads}") String dir,
                                @Value("${app.upload.base-url:/uploads}") String baseUrl) {
        this.root = Path.of(dir).toAbsolutePath().normalize();
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = root.toUri().toString();
        if (!location.endsWith("/")) {
            location += "/";
        }
        // Ten file la UUID, noi dung khong doi, nen cache dai han duoc
        registry.addResourceHandler(baseUrl + "/**")
                .addResourceLocations(location)
                .setCacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePublic());
    }
}