package com.ht.wifiadmin.service.impl;

import com.ht.wifiadmin.inf.config.SyncProperties;
import com.ht.wifiadmin.service.IWifiService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.IntStream;

/**
 * Nightly job that refreshes the local store from the platform so reads stay served from the database.
 * Each CPE is refreshed independently — one failure (missing CPE, platform hiccup) is logged and the run
 * continues. The set of CPE ids comes from {@link SyncProperties} (the platform has no "list" operation).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PlatformSyncService {

    private final IWifiService wifiService;
    private final SyncProperties properties;

    /**
     * Refreshes every configured CPE from the platform, one at a time. A failure on any single CPE is logged
     * and skipped so the remaining CPEs still sync; a summary (synced / skipped counts) is logged at the end.
     * Triggered automatically by the {@code app.sync.cron} schedule.
     */
    @Scheduled(cron = "${app.sync.cron}")
    public void syncFromPlatform() {
        List<String> cpeIds = cpeIds();
        log.info("Platform sync starting for {} CPE(s)", cpeIds.size());

        int synced = 0;
        int skipped = 0;
        for (String cpeId : cpeIds) {
            try {
                wifiService.refreshFromPlatform(cpeId);
                synced++;
            } catch (RuntimeException e) {
                skipped++;
                log.warn("Sync skipped cpeId={}: {}", cpeId, e.getMessage());
            }
        }
        log.info("Platform sync complete: synced={}, skipped={}", synced, skipped);
    }

    private List<String> cpeIds() {
        return IntStream.rangeClosed(1, properties.count())
                .mapToObj(i -> "%s%03d".formatted(properties.cpeIdPrefix(), i))
                .toList();
    }
}
