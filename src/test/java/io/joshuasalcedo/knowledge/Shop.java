package io.joshuasalcedo.knowledge;

import io.joshuasalcedo.knowledge.ownership.OwnerId;
import io.joshuasalcedo.knowledge.ownership.OwnershipScope;
import io.joshuasalcedo.knowledge.taxonomy.*;
import io.joshuasalcedo.knowledge.vocabulary.Vocabulary;

import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.List;

/** A small shop that the tests use. */
final class Shop {

    static final Instant NOW = Instant.parse("2026-01-02T03:04:05Z");
    static final OwnerId ACME_ID = new OwnerId("acme");
    static final OwnershipScope ALL = OwnershipScope.system();
    static final OwnershipScope ACME = OwnershipScope.of(ACME_ID);
    static final OwnershipScope OTHER = OwnershipScope.of(new OwnerId("other"));

    static final Taxonomy TAXONOMY = new Taxonomy(new TaxonomyId("shop"), ALL, "Shop");
    static final FacetDefinition COLOR = facet("color", TagCardinality.SINGLE, true);
    static final FacetDefinition SIZE = facet("size", TagCardinality.MULTIPLE, false);
    static final FacetDefinition ANIMAL = facet("animal", TagCardinality.MULTIPLE, true);

    static final StandardizedTag RED = tag(COLOR, "Red", ALL);
    static final StandardizedTag BLUE = tag(COLOR, "Blue", ALL);
    static final StandardizedTag BIG = tag(SIZE, "Big", ALL);
    static final StandardizedTag DOG = tag(ANIMAL, "Dog", ALL);
    static final StandardizedTag BIG_CAT = tag(ANIMAL, "Big cat", ALL);

    private Shop() {
    }

    static FacetDefinition facet(String code, TagCardinality cardinality, boolean matchByName) {
        return new FacetDefinition(new FacetId(code), TAXONOMY.id(), ALL, code, code, cardinality, matchByName);
    }

    static StandardizedTag tag(FacetDefinition facet, String value, OwnershipScope owner) {
        return StandardizedTag.of(new TagId(facet.code() + ":" + value.toLowerCase()), facet, owner, value);
    }

    static CategoryNode category(String code, @Nullable String parent, String label) {
        return new CategoryNode(new CategoryNodeId(code), TAXONOMY.id(), ALL,
                parent == null ? null : new CategoryNodeId(parent), code, label);
    }

    static DomainTerm term(String name, TermStatus status) {
        return new DomainTerm(new TermId(name), TAXONOMY.id(), ALL, name, "What it is", status);
    }

    static Synonym synonym(OwnershipScope owner, String word, @Nullable String source, @Nullable StandardizedTag tag) {
        return new Synonym(TAXONOMY.id(), owner, word, source, tag == null ? null : Target.of(tag.id()));
    }

    static Target target(StandardizedTag tag) {
        return Target.of(tag.id());
    }

    static Vocabulary.Builder shop() {
        return Vocabulary.of(TAXONOMY).facets(List.of(COLOR, SIZE, ANIMAL)).tags(List.of(RED, BLUE, BIG, DOG, BIG_CAT));
    }
}
