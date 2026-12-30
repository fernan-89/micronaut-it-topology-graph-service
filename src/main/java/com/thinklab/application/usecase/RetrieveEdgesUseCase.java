package com.thinklab.application.usecase;

import com.thinklab.application.dto.response.EdgeResponse;
import com.thinklab.application.mapper.TopologyMapper;
import com.thinklab.domain.model.ElementStatus;
import com.thinklab.domain.repository.EdgeRepository;
import com.thinklab.kit.page.Page;
import com.thinklab.kit.page.PageRequest;
import jakarta.inject.Singleton;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Tenant-scoped Edge listing; {@code nodeId} matches an Edge on either endpoint. */
@Singleton
public class RetrieveEdgesUseCase {

    private final EdgeRepository edgeRepository;

    public RetrieveEdgesUseCase(EdgeRepository edgeRepository) {
        this.edgeRepository = edgeRepository;
    }

    public Mono<Page<EdgeResponse>> execute(UUID organisationId, String relationshipType, UUID nodeId, ElementStatus status, PageRequest part) {
        return edgeRepository.findAllByOrganisationId(organisationId, relationshipType, nodeId, status, part).map(page -> page.map(TopologyMapper::toResponse));
    }
}
