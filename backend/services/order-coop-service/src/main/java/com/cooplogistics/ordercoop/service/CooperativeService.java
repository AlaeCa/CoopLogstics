package com.cooplogistics.ordercoop.service;
import com.cooplogistics.ordercoop.config.CooperativeAccessPolicy;
import com.cooplogistics.ordercoop.dto.*;
import com.cooplogistics.ordercoop.entity.Cooperative;
import com.cooplogistics.ordercoop.exception.ApiException;
import com.cooplogistics.ordercoop.mapper.OrderCoopMapper;
import com.cooplogistics.ordercoop.repository.CooperativeRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

@Service @Validated @Transactional(readOnly=true)
public class CooperativeService {
    private final CooperativeRepository repository;
    private final OrderCoopMapper mapper;
    private final CooperativeAccessPolicy access;
    public CooperativeService(CooperativeRepository repository, OrderCoopMapper mapper, CooperativeAccessPolicy access) {
        this.repository=repository; this.mapper=mapper; this.access=access;
    }
    @Transactional
    public CooperativeResponse create(@NotNull @Valid CooperativeRequest request) {
        access.requireAdministration();
        if (repository.existsByIce(request.ice().strip())) throw ApiException.conflict("ICE deja utilise");
        Cooperative value = new Cooperative(); mapper.update(value, request);
        return mapper.cooperative(repository.saveAndFlush(value));
    }
    public PageResponse<CooperativeResponse> list(Pageable pageable) {
        access.requireAdministration();
        return PageResponse.from(repository.findAll(pageable).map(mapper::cooperative));
    }
    public CooperativeResponse get(Long id) {
        access.requireCooperative(id);
        return mapper.cooperative(repository.findById(id).orElseThrow(() -> ApiException.notFound("Cooperative")));
    }
    @Transactional
    public CooperativeResponse update(Long id, @NotNull @Valid CooperativeRequest request) {
        access.requireAdministration();
        Cooperative value = repository.findById(id).orElseThrow(() -> ApiException.notFound("Cooperative"));
        repository.findByIce(request.ice().strip()).filter(other -> !other.getId().equals(id))
                .ifPresent(other -> { throw ApiException.conflict("ICE deja utilise"); });
        mapper.update(value, request);
        return mapper.cooperative(repository.saveAndFlush(value));
    }
}
