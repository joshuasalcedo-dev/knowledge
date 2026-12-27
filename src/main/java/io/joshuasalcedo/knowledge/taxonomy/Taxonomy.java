package io.joshuasalcedo.knowledge.taxonomy;

import io.joshuasalcedo.knowledge.internal.Checks;
import io.joshuasalcedo.knowledge.ownership.OwnershipScope;

/**
 * A controlled vocabulary, which holds categories, facets, tags, terms and synonyms.
 *
 * <p>If it is everybody's, each owner can add parts of their own to it.
 *
 * @param id        its id
 * @param ownership whose it is
 * @param name      its name
 */
public record Taxonomy(TaxonomyId id, OwnershipScope ownership, String name) {

    /**
     * Checks the values.
     *
     * @param id        its id
     * @param ownership whose it is
     * @param name      its name
     */
    public Taxonomy {
        Checks.present(id, "id");
        Checks.present(ownership, "ownership");
        name = Checks.text(name, "name");
    }
}
