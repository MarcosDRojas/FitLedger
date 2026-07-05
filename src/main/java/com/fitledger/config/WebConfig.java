package com.fitledger.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final String exerciseDataPath;

    public WebConfig(@Value("${fitledger.exercise-data.path}") String exerciseDataPath) {
        this.exerciseDataPath = exerciseDataPath;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = Path.of(exerciseDataPath).toUri().toString();
        registry.addResourceHandler("/images/**").addResourceLocations(location);
    }
}
