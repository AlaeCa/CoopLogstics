package com.cooplogistics.ordercoop.controller;

import com.cooplogistics.ordercoop.security.CooperativeAuthorizationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Permet à un client (application mobile) de connaître sa coopérative de rattachement. */
@RestController
public class MeController {
    public record Me(Long cooperativeId) {}

    private final CooperativeAuthorizationService authorization;

    public MeController(CooperativeAuthorizationService authorization) {
        this.authorization = authorization;
    }

    @GetMapping("/api/me")
    public Me me() {
        authorization.requireRole("MEMBRE_COOP", "ADMIN_COOP");
        return new Me(authorization.requireCooperative(null));
    }
}
