package com.ht.wifiadmin;

import com.ht.wifiadmin.inf.config.SoapProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

/**
 * Entry point for the WiFi Admin REST API (a REST-to-SOAP wrapper around the WiFi platform).
 */
@SpringBootApplication
@EnableConfigurationProperties(SoapProperties.class)
public class WifiAdminApplication {

    public static void main(String[] args) {
        SpringApplication.run(WifiAdminApplication.class, args);
    }
}
