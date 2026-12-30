package com.thinklab.application.usecase;

import com.thinklab.application.dto.response.NodeResponse;
import com.thinklab.application.mapper.TopologyMapper;
import com.thinklab.domain.model.ElementStatus;
import com.thinklab.domain.repository.NodeRepository;
import com.thinklab.kit.page.Page;
import com.thinklab.kit.page.PageRequest;
import jakarta.inject.Singleton;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Tenant-scoped Node listing (BIAN Behavior Qualifier: {@code retrieve} - collection). */
@Singleton
public class RetrieveNodesUseCase {

    private final NodeRepository nodeRepository;

    public RetrieveNodesUseCase(NodeRepository nodeRepository) {
        this.nodeRepository = nodeRepository;
    }

    public Mono<Page<NodeResponse>> execute(UUID organisationId, String nodeType, UUID externalId, ElementStatus status, PageRequest part) {
        return nodeRepository.findAllByOrganisationId(organisationId, nodeType, externalId, status, part).map(page -> page.map(TopologyMapper::toResponse));
    }
}
