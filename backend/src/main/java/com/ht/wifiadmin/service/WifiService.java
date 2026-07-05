package com.ht.wifiadmin.service;

import com.ht.wifiadmin.mapping.WifiMapper;
import com.ht.wifiadmin.model.dto.WifiConfigurationDto;
import com.ht.wifiadmin.platform.generated.WifiConfigurationType;
import com.ht.wifiadmin.soap.WifiPlatformSoapClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Application service for WiFi parameters. Orchestrates business validation, mapping and the SOAP
 * platform call, and is the single place the REST layer depends on.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WifiService {

    private final WifiPlatformSoapClient platformClient;
    private final WifiConfigValidator validator;
    private final WifiMapper mapper;

    /**
     * Fetches the WiFi configuration for a CPE from the platform.
     */
    public WifiConfigurationDto getWifiParameter(String cpeId) {
        log.debug("Fetching WiFi parameters for cpeId={}", cpeId);
        WifiConfigurationType platform = platformClient.getCpe(cpeId);
        return mapper.toDto(platform);
    }

    /**
     * Validates and applies a WiFi configuration on the platform, returning the confirmed state.
     */
    public WifiConfigurationDto updateWifiParameter(WifiConfigurationDto request) {
        validator.validate(request);
        log.debug("Updating WiFi parameters for cpeId={}", request.cpeId());
        WifiConfigurationType applied = platformClient.updateCpe(mapper.toPlatform(request));
        return mapper.toDto(applied);
    }
}
