package com.thinklab.infrastructure.adapter.out.persistence.repository;

import com.mongodb.client.model.IndexModel;
import com.thinklab.kit.data.DeclaredIndexes;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Which indexes the service asks the kit for. That MongoDB creates and obeys them is proved in the integration suite. */
class DeclaredIndexesTest {

    private static List<String> names(DeclaredIndexes declared, Predicate<IndexModel> which) {
        return declared.indexes().stream().filter(which).map(index -> index.getOptions().getName()).toList();
    }

    @Test
    @DisplayName("node: every index keeps the name it has in the databases that already exist")
    void nodeIndexes() {
        NodeIndexes declared = new NodeIndexes();

        assertEquals(NodeMongoRepositoryAdapter.COLLECTION_NAME, declared.collection());
        assertEquals(List.of("organisationId_1_nodeType_1_externalId_1", "organisationId_1_externalId_1", "organisationId_1_createdAt_-1__id_-1"), names(declared, index -> true));
        assertEquals(List.of("organisationId_1_nodeType_1_externalId_1"), names(declared, index -> index.getOptions().isUnique()));
    }

    @Test
    @DisplayName("edge: every index keeps the name it has in the databases that already exist")
    void edgeIndexes() {
        EdgeIndexes declared = new EdgeIndexes();

        assertEquals(EdgeMongoRepositoryAdapter.COLLECTION_NAME, declared.collection());
        assertEquals(List.of("organisationId_1_relationshipType_1_sourceNodeId_1_targetNodeId_1", "organisationId_1_status_1_sourceNodeId_1", "organisationId_1_status_1_targetNodeId_1", "organisationId_1_createdAt_-1__id_-1"), names(declared, index -> true));
        assertEquals(List.of("organisationId_1_relationshipType_1_sourceNodeId_1_targetNodeId_1"), names(declared, index -> index.getOptions().isUnique()));
    }
}
