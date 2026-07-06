package com.ht.wifiadmin.service;

import com.ht.wifiadmin.inf.config.SyncProperties;
import com.ht.wifiadmin.inf.exception.CpeNotFoundException;
import com.ht.wifiadmin.service.impl.PlatformSyncService;
import com.ht.wifiadmin.service.impl.WifiService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/**
 * Unit test for {@link com.ht.wifiadmin.service.impl.PlatformSyncService}: verifies the nightly sync
 * refreshes every configured CPE and keeps going when one refresh fails (a single failure is logged, the
 * remaining CPEs are still synced). Collaborators are mocked via Mockito.
 */
@ExtendWith(MockitoExtension.class)
class PlatformSyncServiceTest {

    @Mock
    WifiService wifiService;

    @Test
    void syncsAllConfiguredCpesAndContinuesWhenOneFails() {
        SyncProperties properties = new SyncProperties("0 0 2 * * *", "CPE_", 3);
        PlatformSyncService sync = new PlatformSyncService(wifiService, properties);

        // CPE_002 fails — the run must still refresh CPE_001 and CPE_003.
        when(wifiService.refreshFromPlatform("CPE_002")).thenThrow(new CpeNotFoundException("CPE_002"));

        sync.syncFromPlatform();

        verify(wifiService).refreshFromPlatform("CPE_001");
        verify(wifiService).refreshFromPlatform("CPE_002");
        verify(wifiService).refreshFromPlatform("CPE_003");
        verifyNoMoreInteractions(wifiService);
    }
}
