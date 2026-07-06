package com.ht.wifiadmin.service.impl;

import com.ht.wifiadmin.inf.config.CacheProperties;
import com.ht.wifiadmin.mapping.WifiMapper;
import com.ht.wifiadmin.mapping.WifiPersistenceMapper;
import com.ht.wifiadmin.model.dto.WifiConfigurationDto;
import com.ht.wifiadmin.persistence.WifiConfigEntity;
import com.ht.wifiadmin.persistence.WifiConfigRepository;
import com.ht.wifiadmin.platform.generated.WifiConfigurationType;
import com.ht.wifiadmin.service.IWifiService;
import com.ht.wifiadmin.service.impl.validator.WifiConfigValidator;
import com.ht.wifiadmin.soap.WifiPlatformSoapClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Application service for WiFi parameters, and the single thing the REST layer depends on.
 *
 * <p>Reads are served from the local store (cache-aside): a fresh row is returned straight from the
 * database, a missing or stale one (older than {@code app.cache.max-age}) is re-fetched from the platform
 * and stored. Writes go to the platform first (source of truth) and are then written through to the store.
 * The nightly {@link PlatformSyncService} calls {@link #refreshFromPlatform(String)} to keep it warm.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WifiService implements IWifiService {

    private final WifiPlatformSoapClient platformClient;
    private final WifiConfigValidator validator;
    private final WifiMapper mapper;
    private final WifiConfigRepository repository;
    private final WifiPersistenceMapper persistenceMapper;
    private final CacheProperties cacheProperties;

    /**
     * {@inheritDoc}
     *
     * <p>Cache-aside: returns the stored row when {@link #isFresh fresh}, otherwise delegates to
     * {@link #refreshFromPlatform}.
     */
    @Override
    @Transactional
    public WifiConfigurationDto getWifiParameter(String cpeId) {
        return repository.findById(cpeId)
                .filter(this::isFresh)
                .map(entity -> {
                    log.debug("Serving cpeId={} from store (last synced {})", cpeId, entity.getLastSyncedAt());
                    return persistenceMapper.toDto(entity);
                })
                .orElseGet(() -> refreshFromPlatform(cpeId));
    }

    /**
     * {@inheritDoc}
     *
     * <p>Write-through: the config is validated, applied on the platform, and only the confirmed result is
     * persisted — a platform failure leaves the store untouched.
     */
    @Override
    @Transactional
    public WifiConfigurationDto updateWifiParameter(WifiConfigurationDto request) {
        validator.validate(request);
        log.debug("Updating WiFi parameters for cpeId={}", request.cpeId());
        WifiConfigurationType applied = platformClient.updateCpe(mapper.toPlatform(request));
        return store(mapper.toDto(applied));
    }

    /**
     * {@inheritDoc}
     *
     * <p>Fetches from the platform via {@link WifiPlatformSoapClient} and {@link #store stores} the result
     * with a refreshed sync timestamp.
     */
    @Override
    @Transactional
    public WifiConfigurationDto refreshFromPlatform(String cpeId) {
        log.debug("Fetching WiFi parameters for cpeId={} from the platform", cpeId);
        WifiConfigurationType platform = platformClient.getCpe(cpeId);
        return store(mapper.toDto(platform));
    }

    private WifiConfigurationDto store(WifiConfigurationDto dto) {
        WifiConfigEntity entity = persistenceMapper.toEntity(dto);
        Instant now = Instant.now();
        entity.setLastSyncedAt(now);
        entity.setUpdatedAt(now);
        return persistenceMapper.toDto(repository.save(entity));
    }

    private boolean isFresh(WifiConfigEntity entity) {
        return entity.getLastSyncedAt().isAfter(Instant.now().minus(cacheProperties.maxAge()));
    }
}
