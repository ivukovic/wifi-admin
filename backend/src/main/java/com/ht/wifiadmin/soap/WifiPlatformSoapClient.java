package com.ht.wifiadmin.soap;

import com.ht.wifiadmin.inf.exception.CpeNotFoundException;
import com.ht.wifiadmin.inf.exception.PlatformException;
import com.ht.wifiadmin.platform.generated.GetCpeIdRequest;
import com.ht.wifiadmin.platform.generated.UpdateCpeIdRequest;
import com.ht.wifiadmin.platform.generated.WifiConfigurationType;
import com.ht.wifiadmin.platform.generated.WifiPlatformPortType;
import jakarta.xml.ws.WebServiceException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.cxf.binding.soap.SoapFault;
import org.springframework.stereotype.Component;

/**
 * Adapter over the generated WiFi platform JAX-WS client. Invokes {@code getCpeID} / {@code updateCpeId}
 * and translates SOAP faults and transport failures into the application's exception vocabulary
 * ({@link CpeNotFoundException}, {@link PlatformException}).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WifiPlatformSoapClient {

    private final WifiPlatformPortType port;

    /**
     * Calls {@code getCpeID}.
     */
    public WifiConfigurationType getCpe(String cpeId) {
        GetCpeIdRequest request = new GetCpeIdRequest();
        request.setCpeId(cpeId);
        try {
            return port.getCpeID(request).getConfiguration();
        } catch (WebServiceException e) {
            throw translate(e, cpeId, "getCpeID");
        }
    }

    /**
     * Calls {@code updateCpeId} (replaces the whole WiFi configuration, despite the name).
     */
    public WifiConfigurationType updateCpe(WifiConfigurationType configuration) {
        UpdateCpeIdRequest request = new UpdateCpeIdRequest();
        request.setConfiguration(configuration);
        try {
            return port.updateCpeId(request).getConfiguration();
        } catch (WebServiceException e) {
            throw translate(e, configuration.getCpeId(), "updateCpeId");
        }
    }

    /**
     * A SOAP fault carrying a {@code NotFound} code/reason means the CPE is missing (→ 404); any other fault
     * is an upstream platform failure (→ 502); a {@link WebServiceException} with no fault in the chain is a
     * transport failure (→ 502). CXF wraps the fault as a {@code WebServiceException} over a {@link SoapFault}.
     */
    private RuntimeException translate(WebServiceException e, String cpeId, String operation) {
        SoapFault fault = findSoapFault(e);
        if (fault == null) {
            return new PlatformException("Failed to reach the WiFi platform (" + operation + ")", e);
        }
        String code = fault.getFaultCode() != null ? fault.getFaultCode().getLocalPart() : "";
        String reason = fault.getMessage() != null ? fault.getMessage() : "";
        if (code.toLowerCase().contains("notfound") || reason.toLowerCase().contains("not found")) {
            return new CpeNotFoundException(cpeId);
        }
        log.warn("Platform SOAP fault [code={}]: {}", code, reason);
        return new PlatformException("Platform SOAP fault: " + reason, e);
    }

    private SoapFault findSoapFault(Throwable t) {
        for (Throwable cause = t; cause != null; cause = cause.getCause()) {
            if (cause instanceof SoapFault soapFault) {
                return soapFault;
            }
        }
        return null;
    }
}
