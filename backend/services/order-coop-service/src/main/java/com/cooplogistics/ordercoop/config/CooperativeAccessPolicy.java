package com.cooplogistics.ordercoop.config;
import com.cooplogistics.ordercoop.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** Phase 3 extension point. A request parameter NEVER establishes an identity. */
@Component
public class CooperativeAccessPolicy {
    private final boolean demoAccess;
    public CooperativeAccessPolicy(@Value("${order-coop.demo-access:false}") boolean demoAccess,
                                   @Value("${server.address:}") String address) {
        if (demoAccess && !"127.0.0.1".equals(address) && !"::1".equals(address)) {
            throw new IllegalStateException("Local demonstration requires a loopback server address");
        }
        this.demoAccess = demoAccess;
    }
    public void requireAdministration() { requireLocalDemo(); }
    public void requireCooperative(Long requestedCooperativeId) {
        // Later: compare trusted authenticated membership with requestedCooperativeId.
        requireLocalDemo();
    }
    private void requireLocalDemo() {
        if (!demoAccess) throw new ApiException(HttpStatus.FORBIDDEN,
                "API metier fermee en attente de la securite. Demonstration locale explicite uniquement.");
    }
}
