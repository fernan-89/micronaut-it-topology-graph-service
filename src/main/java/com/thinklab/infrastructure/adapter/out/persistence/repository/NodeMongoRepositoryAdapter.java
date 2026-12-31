package com.thinklab.infrastructure.adapter.out.persistence.repository;

import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Updates;
import com.mongodb.reactivestreams.client.MongoCollection;
import com.thinklab.domain.exception.DuplicateNodeException;
import com.thinklab.domain.exception.InvalidNodeStatusException;
import com.thinklab.domain.exception.NodeNotFoundException;
import com.thinklab.domain.model.AuditEntry;
import com.thinklab.domain.model.ElementStatus;
import com.thinklab.domain.model.Node;
import com.thinklab.domain.repository.NodeRepository;
import com.thinklab.infrastructure.adapter.out.persistence.entity.AuditEntryDocument;
import com.thinklab.infrastructure.adapter.out.persistence.entity.NodeDocument;
import com.thinklab.infrastructure.adapter.out.persistence.entity.NodeDocument.NodePersistenceMapper;
import com.thinklab.kit.data.ListOrder;
import com.thinklab.kit.data.MongoFailures;
import com.thinklab.kit.data.MongoPages;
import com.thinklab.kit.data.ServiceDatabase;
import com.thinklab.kit.page.Page;
import com.thinklab.kit.page.PageRequest;
import jakarta.inject.Singleton;
import org.bson.conversions.Bson;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** MongoDB Reactive adapter for {@link NodeRepository}: every transition is one atomic $set + $push. */
@Singleton
public class NodeMongoRepositoryAdapter implements NodeRepository {

    static final String COLLECTION_NAME = "nodes";
    static final ListOrder<NodeDocument> NEWEST_FIRST = ListOrder.descending("createdAt", NodeDocument::getCreatedAt, NodeDocument::getId);
    private static final Logger log = LoggerFactory.getLogger(NodeMongoRepositoryAdapter.class);
    private static final String FIELD_ID = "_id";
    private static final String FIELD_ORGANISATION = "organisationId";
    private static final String FIELD_STATUS = "status";
    private static final String FIELD_UPDATED_AT = "updatedAt";
    private static final String FIELD_AUDIT_TRAIL = "auditTrail";

    private final ServiceDatabase database;

    public NodeMongoRepositoryAdapter(ServiceDatabase database) {
        this.database = database;
    }

    private MongoCollection<NodeDocument> getCollection() {
        return database.collection(COLLECTION_NAME, NodeDocument.class);
    }

    @Override
    public Mono<Node> create(Node node) {
        log.debug("[PERSISTENCE] Monolithic create for Node Aggregate: {}", node.getId());
        return Mono.from(getCollection().insertOne(NodePersistenceMapper.toDocument(node)))
                .map(result -> node)
                .onErrorMap(e -> MongoFailures.isDuplicateKey(e, NodeIndexes.NODE_KEY), e -> new DuplicateNodeException(String.format(
                        "A Node already exists for organisation [%s], type [%s] and externalId [%s].",
                        node.getOrganisationId(), node.getNodeType(), node.getExternalId())));
    }

    @Override
    public Mono<Node> findById(UUID id, UUID organisationId) {
        return Mono.from(getCollection().find(Filters.and(Filters.eq(FIELD_ID, id), Filters.eq("organisationId", organisationId))).first()).map(NodePersistenceMapper::toDomain);
    }

    @Override
    public Mono<Page<Node>> findAllByOrganisationId(UUID organisationId, String nodeType, UUID externalId, ElementStatus status, PageRequest part) {
        List<Bson> filters = new ArrayList<>();
        filters.add(Filters.eq(FIELD_ORGANISATION, organisationId));
        if (nodeType != null) {
            filters.add(Filters.eq("nodeType", nodeType));
        }
        if (externalId != null) {
            filters.add(Filters.eq("externalId", externalId));
        }
        if (status != null) {
            filters.add(Filters.eq(FIELD_STATUS, status.name()));
        }
        return MongoPages.read(getCollection(), Filters.and(filters), NEWEST_FIRST, part, FIELD_AUDIT_TRAIL).map(page -> page.map(NodePersistenceMapper::toDomain));
    }

    @Override
    public Flux<Node> findActiveByOrganisationIdAndIds(UUID organisationId, Collection<UUID> ids) {
        Bson filter = Filters.and(Filters.eq(FIELD_ORGANISATION, organisationId), Filters.in(FIELD_ID, ids),
                Filters.eq(FIELD_STATUS, ElementStatus.ACTIVE.name()));
        return Flux.from(getCollection().find(filter)).map(NodePersistenceMapper::toDomain);
    }

    @Override
    public Mono<Void> updateInfo(UUID id, String label, Map<String, String> attributes, AuditEntry auditEntry) {
        return executeGuarded(id, auditEntry, Updates.combine(
                Updates.set("label", label),
                Updates.set("attributes", new LinkedHashMap<>(attributes)),
                Updates.set(FIELD_UPDATED_AT, Instant.now()),
                Updates.push(FIELD_AUDIT_TRAIL, AuditEntryDocument.fromDomain(auditEntry))));
    }

    @Override
    public Mono<Void> updateStatus(UUID id, ElementStatus status, AuditEntry auditEntry) {
        return executeGuarded(id, auditEntry, Updates.combine(
                Updates.set(FIELD_STATUS, status.name()),
                Updates.set(FIELD_UPDATED_AT, Instant.now()),
                Updates.push(FIELD_AUDIT_TRAIL, AuditEntryDocument.fromDomain(auditEntry))));
    }

    /** A guarded write (platform race audit): only if the node still has the status the caller read, the {@code fromStatus} of the audit entry. */
    private Mono<Void> executeGuarded(UUID id, AuditEntry auditEntry, Bson update) {
        Bson filter = Filters.and(Filters.eq(FIELD_ID, id), Filters.eq("status", auditEntry.fromStatus().name()));
        return Mono.from(getCollection().updateOne(filter, update))
                .flatMap(result -> {
                    if (result.getMatchedCount() > 0) {
                        return Mono.<Void>empty();
                    }
                    return Mono.from(getCollection().countDocuments(Filters.eq(FIELD_ID, id)))
                            .flatMap(count -> count == 0
                                    ? Mono.<Void>error(new NodeNotFoundException(id))
                                    : Mono.<Void>error(new InvalidNodeStatusException(
                                            "The node was changed by someone else while this change was being recorded; read it again and retry.")));
                });
    }
}
