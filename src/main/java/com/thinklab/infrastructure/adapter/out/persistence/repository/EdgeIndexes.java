package com.thinklab.infrastructure.adapter.out.persistence.repository;

import com.mongodb.client.model.IndexModel;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.thinklab.kit.data.DeclaredIndexes;
import jakarta.inject.Singleton;

import java.util.List;

/**
 * The indexes of the collection, which the kit creates at startup (kit ADR-012). The unique one refuses a repeated edge, and the other two
 * are what the traversal follows, one in each direction.
 */
@Singleton
public class EdgeIndexes implements DeclaredIndexes {

    static final String EDGE_KEY = "organisationId_1_relationshipType_1_sourceNodeId_1_targetNodeId_1";

    @Override
    public String collection() {
        return EdgeMongoRepositoryAdapter.COLLECTION_NAME;
    }

    @Override
    public List<IndexModel> indexes() {
        return List.of(
                new IndexModel(Indexes.ascending("organisationId", "relationshipType", "sourceNodeId", "targetNodeId"),
                        new IndexOptions().name(EDGE_KEY).unique(true)),
                new IndexModel(Indexes.ascending("organisationId", "status", "sourceNodeId"),
                        new IndexOptions().name("organisationId_1_status_1_sourceNodeId_1")),
                new IndexModel(Indexes.ascending("organisationId", "status", "targetNodeId"),
                        new IndexOptions().name("organisationId_1_status_1_targetNodeId_1")),
                EdgeMongoRepositoryAdapter.NEWEST_FIRST.index("organisationId"));
    }
}
