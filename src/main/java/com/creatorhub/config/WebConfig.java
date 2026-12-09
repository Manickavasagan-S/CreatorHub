package com.creatorhub.config;

import com.creatorhub.service.FileStorage;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {
    private final FileStorage storage;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String folder = storage.imageFolder().toUri().toString();
        registry.addResourceHandler("/uploads/images/**")
                .addResourceLocations(folder.endsWith("/") ? folder : folder + "/");
    }
}
