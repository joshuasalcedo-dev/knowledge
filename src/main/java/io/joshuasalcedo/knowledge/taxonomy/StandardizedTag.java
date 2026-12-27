package io.joshuasalcedo.knowledge.taxonomy;

import io.joshuasalcedo.knowledge.internal.Checks;
import io.joshuasalcedo.knowledge.ownership.OwnershipScope;

import io.joshuasalcedo.knowledge.KnowledgeException;
import io.joshuasalcedo.knowledge.KnowledgeException.Reason;

import org.jspecify.annotations.Nullable;

/**
 * One tag of a facet, such as "Red" of "Color".
 *
 * <p>A tag that is retired stays, so that what was tagged with it before still leads to the right one.
 *
 * @param id         its id
 * @param taxonomyId the taxonomy it is in
 * @param facetId    the facet it is of
 * @param ownership  whose it is
 * @param value      its name
 * @param status     whether it is in use
 * @param replacedBy the tag to use instead, or {@code null} if there is none
 */
public record StandardizedTag(
        TagId id,
        TaxonomyId taxonomyId,
        FacetId facetId,
        OwnershipScope ownership,
        String value,
        TagStatus status,
        @Nullable TagId replacedBy) {

    /**
     * Checks the values.
     *
     * @param id         its id
     * @param taxonomyId the taxonomy it is in
     * @param facetId    the facet it is of
     * @param ownership  whose it is
     * @param value      its name
     * @param status     whether it is in use
     * @param replacedBy the tag to use instead; none while active, and always there once merged
     */
    public StandardizedTag {
        Checks.present(id, "id");
        Checks.present(taxonomyId, "taxonomyId");
        Checks.present(facetId, "facetId");
        Checks.present(ownership, "ownership");
        value = Checks.text(value, "value");
        Checks.present(status, "status");
        Checks.that(!id.equals(replacedBy), "a tag must not replace itself");
        Checks.that(status != TagStatus.ACTIVE || replacedBy == null, "an active tag has no replacement");
        Checks.that(status != TagStatus.MERGED || replacedBy != null, "a merged tag needs its replacement");
    }

    /**
     * Makes a tag that is in use.
     *
     * @param id        its id
     * @param facet     the facet it is of
     * @param ownership whose it is
     * @param value     its name
     * @return the tag
     * @throws KnowledgeException if the facet belongs to another owner, or a value is missing
     */
    public static StandardizedTag of(TagId id, FacetDefinition facet, OwnershipScope ownership, String value) {
        Checks.present(facet, "facet");
        Checks.that(Checks.present(ownership, "ownership").mayPointTo(facet.ownership()),
                "a tag that is " + ownership + " can't be in a facet that is " + facet.ownership());
        return new StandardizedTag(id, facet.taxonomyId(), facet.id(), ownership, value, TagStatus.ACTIVE, null);
    }

    /**
     * Takes the tag out of use.
     *
     * @return the retired tag, without a replacement
     * @throws KnowledgeException if the tag is not active
     */
    public StandardizedTag deprecate() {
        return retire(TagStatus.DEPRECATED, null);
    }

    /**
     * Takes the tag out of use and names the one to use instead.
     *
     * @param replacement an active tag of the same facet
     * @return the retired tag
     * @throws KnowledgeException if one of the two is not active, or the replacement does not fit
     */
    public StandardizedTag deprecate(StandardizedTag replacement) {
        return retire(TagStatus.DEPRECATED, Checks.present(replacement, "replacement"));
    }

    /**
     * Says that this is the same as another tag.
     *
     * @param replacement an active tag of the same facet
     * @return the merged tag
     * @throws KnowledgeException if one of the two is not active, or the replacement does not fit
     */
    public StandardizedTag mergeInto(StandardizedTag replacement) {
        return retire(TagStatus.MERGED, Checks.present(replacement, "replacement"));
    }

    private StandardizedTag retire(TagStatus next, @Nullable StandardizedTag replacement) {
        if (status != TagStatus.ACTIVE) {
            throw new KnowledgeException(Reason.WRONG_STATE, "tag " + id + " is already " + status);
        }
        if (replacement != null) {
            Checks.that(replacement.status == TagStatus.ACTIVE, "the replacement must be active");
            Checks.that(replacement.facetId.equals(facetId), "the replacement must be of the same facet");
            Checks.that(ownership.mayPointTo(replacement.ownership),
                    "a tag that is " + ownership + " can't be replaced by one that is " + replacement.ownership);
        }
        return new StandardizedTag(id, taxonomyId, facetId, ownership, value, next,
                replacement == null ? null : replacement.id);
    }
}
