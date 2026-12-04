package com.cooplogistics.ordercoop.controller;
import com.cooplogistics.ordercoop.exception.ApiException;
import com.cooplogistics.ordercoop.repository.AdresseRepository;
import com.cooplogistics.ordercoop.security.CooperativeAuthorizationService;
import com.cooplogistics.ordercoop.service.Geocoder;
import org.springframework.web.bind.annotation.*;
@RestController
public class GeocodingController {
    private final AdresseRepository addresses;
    private final CooperativeAuthorizationService auth;
    private final Geocoder geo;
    public GeocodingController(AdresseRepository addresses,CooperativeAuthorizationService auth,Geocoder geo){
        this.addresses=addresses;this.auth=auth;this.geo=geo;
    }
    @GetMapping("/api/adresses/{id}/geocodage")
    public Geocoder.Coordinates geocode(@PathVariable long id){
        auth.requireRole("ADMIN_COOP");
        var a=addresses.findById(id).orElseThrow(()->ApiException.notFound("Adresse"));
        return geo.search(a.getLibelle()+", "+a.getVille());
    }
}
