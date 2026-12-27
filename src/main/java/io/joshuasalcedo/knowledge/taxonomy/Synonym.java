package io.joshuasalcedo.knowledge.taxonomy;

import io.joshuasalcedo.knowledge.internal.Checks;
import io.joshuasalcedo.knowledge.ownership.OwnershipScope;

import org.jspecify.annotations.Nullable;

/**
 * What a word means: another name for a category, a tag or a term, or nothing at all.
 *
 * <p>It can hold for one source only, such as a website with words of its own.
 *
 * @param taxonomyId the taxonomy it is in
 * @param ownership  whose it is
 * @param word       the word as it was written
 * @param source     where the word means this, or {@code null} if everywhere
 * @param target     what it means, or {@code null} if somebody decided that it means nothing
 */
public record Synonym(
        TaxonomyId taxonomyId,
        OwnershipScope ownership,
        String word,
        @Nullable String source,
        @Nullable Target target) {

    /**
     * Checks the values.
     *
     * @param taxonomyId the taxonomy it is in
     * @param ownership  whose it is
     * @param word       the word as it was written
     * @param source     where the word means this, or {@code null} if everywhere
     * @param target     what it means, or {@code null} if it means nothing
     */
    public Synonym {
        Checks.present(taxonomyId, "taxonomyId");
        Checks.present(ownership, "ownership");
        word = Checks.text(word, "word");
        source = source == null ? null : Checks.text(source, "source");
    }
}
