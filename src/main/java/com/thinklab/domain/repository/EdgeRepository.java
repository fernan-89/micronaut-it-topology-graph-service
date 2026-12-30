package com.thinklab.domain.repository;

import com.thinklab.domain.model.AuditEntry;
import com.thinklab.domain.model.Edge;
import com.thinklab.domain.model.ElementStatus;
import com.thinklab.kit.page.Page;
import com.thinklab.kit.page.PageRequest;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Outbound Port for Edge persistence (same granular-update rule as {@link NodeRepository}). */
public interface EdgeRepository {

    Mono<Edge> create(Edge edge);

    Mono<Edge> findById(UUID id, UUID organisationId);

    /**
     * Tenant-scoped listing; every filter except the tenant is optional. {@code nodeId} matches an edge
     * on either endpoint.
     * One part of the list, newest first, without the audit trail of each.
     */
    Mono<Page<Edge>> findAllByOrganisationId(UUID organisationId, String relationshipType, UUID nodeId, ElementStatus status, PageRequest part);

    Mono<Void> updateStatus(UUID id, ElementStatus status, AuditEntry auditEntry);
}
