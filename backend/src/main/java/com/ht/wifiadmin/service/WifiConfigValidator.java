package com.ht.wifiadmin.service;

import com.ht.wifiadmin.inf.exception.InvalidWifiConfigException;
import com.ht.wifiadmin.model.dto.EncryptionType;
import com.ht.wifiadmin.model.dto.WifiConfigurationDto;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Business rules that Bean Validation annotations cannot express (they are cross-field).
 * Violations become HTTP 400 with a stable {@code code} the client can branch on.
 */
@Component
public class WifiConfigValidator {

    private static final int PSK_MIN_LENGTH = 8;
    private static final int PSK_MAX_LENGTH = 63;

    public void validate(WifiConfigurationDto config) {
        EncryptionType encryption = config.effectiveEncryptionType();
        boolean hasPassword = StringUtils.hasText(config.password());

        if (encryption == EncryptionType.OPEN) {
            if (hasPassword) {
                throw new InvalidWifiConfigException(
                        "PASSWORD_NOT_ALLOWED",
                        "An OPEN network must not carry a password.");
            }
            return;
        }

        if (!hasPassword) {
            throw new InvalidWifiConfigException(
                    "PASSWORD_REQUIRED",
                    "Encryption type " + encryption + " requires a password.");
        }

        if (encryption.isPreSharedKey()) {
            int length = config.password().length();
            if (length < PSK_MIN_LENGTH || length > PSK_MAX_LENGTH) {
                throw new InvalidWifiConfigException(
                        "PASSWORD_LENGTH_INVALID",
                        "A WPA pre-shared key must be between " + PSK_MIN_LENGTH
                                + " and " + PSK_MAX_LENGTH + " characters.");
            }
        }
    }
}
