package io.joshuasalcedo.knowledge.taxonomy;

import io.joshuasalcedo.knowledge.internal.Checks;
import io.joshuasalcedo.knowledge.ownership.OwnershipScope;

import org.jspecify.annotations.Nullable;

/**
 * A node in the tree of categories. Something is put into a category without children only.
 *
 * @param id         its id
 * @param taxonomyId the taxonomy it is in
 * @param ownership  whose it is
 * @param parentId   the category above it, or {@code null} at the top
 * @param code       its short name in a path such as {@code /shop/shoes}
 * @param label      its name for people
 */
public record CategoryNode(
        CategoryNodeId id,
        TaxonomyId taxonomyId,
        OwnershipScope ownership,
        @Nullable CategoryNodeId parentId,
        String code,
        String label) {

    /**
     * Checks the values.
     *
     * @param id         its id
     * @param taxonomyId the taxonomy it is in
     * @param ownership  whose it is
     * @param parentId   the category above it, or {@code null} at the top
     * @param code       its short name in a path; must not contain a slash
     * @param label      its name for people
     */
    public CategoryNode {
        Checks.present(id, "id");
        Checks.present(taxonomyId, "taxonomyId");
        Checks.present(ownership, "ownership");
        code = Checks.text(code, "code");
        label = Checks.text(label, "label");
        Checks.that(code.indexOf('/') < 0, "code must not contain '/'");
        Checks.that(!id.equals(parentId), "a category must not be its own parent");
    }
}
