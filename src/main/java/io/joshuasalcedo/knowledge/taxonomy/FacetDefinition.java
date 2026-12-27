package io.joshuasalcedo.knowledge.taxonomy;

import io.joshuasalcedo.knowledge.internal.Checks;
import io.joshuasalcedo.knowledge.ownership.OwnershipScope;

/**
 * A kind of tag, such as "Color", and the rules for its tags.
 *
 * @param id          its id
 * @param taxonomyId  the taxonomy it is in
 * @param ownership   whose it is
 * @param code        its short name in a key such as {@code color:red}
 * @param name        its name for people
 * @param cardinality how many of its tags something can have
 * @param matchByName whether the name of a tag alone is enough to recognise it. If its names mean too many things,
 *                    such as "Big", only synonyms and full keys such as {@code size:big} lead to its tags
 */
public record FacetDefinition(
        FacetId id,
        TaxonomyId taxonomyId,
        OwnershipScope ownership,
        String code,
        String name,
        TagCardinality cardinality,
        boolean matchByName) {

    /**
     * Checks the values.
     *
     * @param id          its id
     * @param taxonomyId  the taxonomy it is in
     * @param ownership   whose it is
     * @param code        its short name in a key; must not contain a colon
     * @param name        its name for people
     * @param cardinality how many of its tags something can have
     * @param matchByName whether the name of a tag alone is enough to recognise it
     */
    public FacetDefinition {
        Checks.present(id, "id");
        Checks.present(taxonomyId, "taxonomyId");
        Checks.present(ownership, "ownership");
        code = Checks.text(code, "code");
        name = Checks.text(name, "name");
        Checks.present(cardinality, "cardinality");
        Checks.that(code.indexOf(':') < 0, "code must not contain ':'");
    }
}
