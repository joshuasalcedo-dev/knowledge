package io.joshuasalcedo.knowledge.taxonomy;

import io.joshuasalcedo.knowledge.internal.Checks;

/**
 * Points to a category, a tag or a term.
 *
 * @param kind which of them it is
 * @param id   its id
 */
public record Target(TargetKind kind, String id) {

    /**
     * Checks the values.
     *
     * @param kind which of them it is
     * @param id   its id
     */
    public Target {
        Checks.present(kind, "kind");
        id = Checks.text(id, "id");
    }

    /**
     * Points to a category.
     *
     * @param id its id
     * @return the target
     */
    public static Target of(CategoryNodeId id) {
        return new Target(TargetKind.CATEGORY, id.value());
    }

    /**
     * Points to a tag.
     *
     * @param id its id
     * @return the target
     */
    public static Target of(TagId id) {
        return new Target(TargetKind.TAG, id.value());
    }

    /**
     * Points to a term.
     *
     * @param id its id
     * @return the target
     */
    public static Target of(TermId id) {
        return new Target(TargetKind.TERM, id.value());
    }
}
