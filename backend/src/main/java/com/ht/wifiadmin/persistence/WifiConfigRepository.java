package com.ht.wifiadmin.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for the locally cached CPE WiFi configurations. */
public interface WifiConfigRepository extends JpaRepository<WifiConfigEntity, String> {
}
