package com.ht.wifiadmin.controller;

import com.ht.wifiadmin.inf.exception.handler.GlobalExceptionHandler;
import com.ht.wifiadmin.model.dto.WifiConfigurationDto;
import com.ht.wifiadmin.service.WifiService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * REST API for WiFi parameters ({@code openapi/openapi.yaml}). A thin layer: it delegates to
 * {@link WifiService} and lets {@link GlobalExceptionHandler} translate failures to HTTP responses.
 */
@RestController
@Validated
@RequiredArgsConstructor
public class WifiController {

    private final WifiService wifiService;

    @GetMapping("/wifi-parameter/{cpeId}")
    public WifiConfigurationDto getWifiParameter(@PathVariable @NotBlank String cpeId) {
        return wifiService.getWifiParameter(cpeId);
    }

    @PutMapping("/wifi-parameter")
    public WifiConfigurationDto putWifiParameter(@Valid @RequestBody WifiConfigurationDto configuration) {
        return wifiService.updateWifiParameter(configuration);
    }
}
