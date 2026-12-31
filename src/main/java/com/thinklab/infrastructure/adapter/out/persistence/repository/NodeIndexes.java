package com.thinklab.infrastructure.adapter.out.persistence.repository;

import com.mongodb.client.model.IndexModel;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.thinklab.kit.data.DeclaredIndexes;
import jakarta.inject.Singleton;

import java.util.List;

/**
 * The indexes of the collection, which the kit creates at startup (kit ADR-012). The unique one is what refuses a repeated node when two
 * requests arrive together.
 */
@Singleton
public class NodeIndexes implements DeclaredIndexes {

    static final String NODE_KEY = "organisationId_1_nodeType_1_externalId_1";

    @Override
    public String collection() {
        return NodeMongoRepositoryAdapter.COLLECTION_NAME;
    }

    @Override
    public List<IndexModel> indexes() {
        return List.of(
                new IndexModel(Indexes.ascending("organisationId", "nodeType", "externalId"), new IndexOptions().name(NODE_KEY).unique(true)),
                // Whoever has the id of an asset does not know the type its node was given, which is what the index above starts with.
                new IndexModel(Indexes.ascending("organisationId", "externalId"), new IndexOptions().name("organisationId_1_externalId_1")),
                NodeMongoRepositoryAdapter.NEWEST_FIRST.index("organisationId"));
    }
}
