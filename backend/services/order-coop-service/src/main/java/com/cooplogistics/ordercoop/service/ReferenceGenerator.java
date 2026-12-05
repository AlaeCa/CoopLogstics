package com.cooplogistics.ordercoop.service;
import org.springframework.stereotype.Component;
import java.util.UUID;
@Component
public class ReferenceGenerator {
    public String commande() { return "CMD-" + UUID.randomUUID(); }
    public String colis() { return "COL-" + UUID.randomUUID(); }
}
