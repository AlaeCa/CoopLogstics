package com.cooplogistics.ordercoop.service;
import com.cooplogistics.ordercoop.security.CooperativeAuthorizationService;
import com.cooplogistics.ordercoop.dto.*;
import com.cooplogistics.ordercoop.exception.ApiException;
import com.cooplogistics.ordercoop.mapper.OrderCoopMapper;
import com.cooplogistics.ordercoop.repository.AdresseRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

@Service @Validated @Transactional(readOnly=true)
public class AdresseService {
    private final AdresseRepository repository;
    private final OrderCoopMapper mapper;
    private final CooperativeAuthorizationService access;
    public AdresseService(AdresseRepository repository, OrderCoopMapper mapper, CooperativeAuthorizationService access) {
        this.repository=repository; this.mapper=mapper; this.access=access;
    }
    @Transactional
    public AdresseResponse create(@NotNull @Valid AdresseRequest request) {
        access.requireRole("ADMIN_COOP", "SERVICE_TECHNIQUE");
        if ((request.latitude()==null) != (request.longitude()==null))
            throw ApiException.badRequest("Fournir latitude et longitude ensemble");
        return mapper.adresse(repository.saveAndFlush(mapper.adresse(request)));
    }
    public AdresseResponse get(Long id) {
        access.requireRole("ADMIN_COOP", "SERVICE_TECHNIQUE");
        return mapper.adresse(repository.findById(id).orElseThrow(() -> ApiException.notFound("Adresse")));
    }
    public PageResponse<AdresseResponse> list(String ville, Pageable pageable) {
        access.requireRole("ADMIN_COOP", "SERVICE_TECHNIQUE");
        return PageResponse.from((ville==null ? repository.findAll(pageable) : repository.findByVille(ville, pageable)).map(mapper::adresse));
    }
}
