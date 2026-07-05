package com.ht.wifiadmin.inf.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC tweaks. Exposes a clean {@code /docs} URL for the Scalar API reference
 * (static page under {@code static/docs/index.html}, rendering the bundled {@code /openapi.yaml}).
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/docs").setViewName("forward:/docs/index.html");
    }
}
