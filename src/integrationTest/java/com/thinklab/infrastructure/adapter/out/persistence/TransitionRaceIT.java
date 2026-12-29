package com.thinklab.infrastructure.adapter.out.persistence;

import com.thinklab.kit.test.Containers;
import com.thinklab.application.usecase.ControlNodeUseCase;
import com.thinklab.domain.exception.InvalidNodeStatusException;
import com.thinklab.domain.model.ElementStatus;
import com.thinklab.domain.model.Node;
import com.thinklab.domain.repository.NodeRepository;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import io.micronaut.test.support.TestPropertyProvider;
import jakarta.inject.Inject;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The node retire race against a real MongoDB (platform race audit, ACTION-PLAN 0.5): ten retirements of one node at once have exactly one winner. */
@MicronautTest(packages = "com.thinklab", transactional = false)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class TransitionRaceIT implements TestPropertyProvider {

    private static final String DATABASE = "it_topology_graph_race_it";
    private static final String EXECUTOR = "op-1";

    @Override
    public Map<String, String> getProperties() {
        return Map.of("mongodb.uri", Containers.mongoUri(DATABASE));
    }

    @Inject NodeRepository nodes;
    @Inject ControlNodeUseCase control;

    @Test
    @DisplayName("ten retirements of one node at once: exactly one wins, the others are refused with a conflict")
    void tenRetirementsAtOnce() {
        UUID organisationId = UUID.randomUUID();
        Node node = nodes.create(Node.createNew(UUID.randomUUID(), organisationId, "ASSET", UUID.randomUUID(), "db-01", Map.of(), EXECUTOR)).block();

        List<String> results = Flux.range(0, 10)
                .flatMap(i -> control.execute(node.getId(), organisationId, ControlNodeUseCase.Action.RETIRE, EXECUTOR).thenReturn("OK")
                        .onErrorResume(e -> Mono.just(e.getClass().getSimpleName())), 10)
                .collectList().block(Duration.ofSeconds(30));

        assertEquals(1, results.stream().filter("OK"::equals).count(), results.toString());
        assertEquals(9, results.stream().filter(InvalidNodeStatusException.class.getSimpleName()::equals).count(), results.toString());
        Node stored = nodes.findById(node.getId(), organisationId).block();
        assertEquals(ElementStatus.RETIRED, stored.getStatus());
        assertEquals(2, stored.getAuditTrail().size(), "one entry for creating and one for the single retire that won");
    }
}
