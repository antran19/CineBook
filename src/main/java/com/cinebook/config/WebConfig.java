package com.cinebook.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * WebConfig - Cấu hình tĩnh cho Spring MVC
 * 
 * Cấu hình serve file tĩnh từ thư mục uploads/ cho poster phim.
 * URL /uploads/** → file từ thư mục uploads/ trên đĩa.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // Serve uploaded files (poster phim) từ thư mục uploads/
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:uploads/");
    }
}
