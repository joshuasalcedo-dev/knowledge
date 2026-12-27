package io.joshuasalcedo.knowledge.taxonomy;

import io.joshuasalcedo.knowledge.internal.Checks;
import io.joshuasalcedo.knowledge.ownership.OwnershipScope;

import io.joshuasalcedo.knowledge.KnowledgeException;
import io.joshuasalcedo.knowledge.KnowledgeException.Reason;

/**
 * An entry of a glossary: a name and what it means. Other names for it are {@link Synonym}s.
 *
 * @param id         its id
 * @param taxonomyId the taxonomy it is in
 * @param ownership  whose it is
 * @param name       its name
 * @param definition what it means; empty is fine only while it is proposed
 * @param status     whether it is in use
 */
public record DomainTerm(
        TermId id, TaxonomyId taxonomyId, OwnershipScope ownership, String name, String definition, TermStatus status) {

    /**
     * Checks the values.
     *
     * @param id         its id
     * @param taxonomyId the taxonomy it is in
     * @param ownership  whose it is
     * @param name       its name
     * @param definition what it means; empty is fine only while it is proposed
     * @param status     whether it is in use
     */
    public DomainTerm {
        Checks.present(id, "id");
        Checks.present(taxonomyId, "taxonomyId");
        Checks.present(ownership, "ownership");
        name = Checks.text(name, "name");
        definition = Checks.present(definition, "definition").strip();
        Checks.present(status, "status");
        Checks.that(status == TermStatus.PROPOSED || !definition.isEmpty(), "a term needs a definition to be used");
    }

    /**
     * Sets what a proposed term means.
     *
     * @param meaning what it means
     * @return the term with that definition
     * @throws KnowledgeException if the term is not proposed, or the text is blank
     */
    public DomainTerm define(String meaning) {
        return next(TermStatus.PROPOSED, TermStatus.PROPOSED, Checks.text(meaning, "definition"));
    }

    /**
     * Takes a proposed term into use.
     *
     * @return the approved term
     * @throws KnowledgeException if the term is not proposed, or has no definition
     */
    public DomainTerm approve() {
        return next(TermStatus.PROPOSED, TermStatus.APPROVED, definition);
    }

    /**
     * Takes an approved term out of use.
     *
     * @return the retired term
     * @throws KnowledgeException if the term is not approved
     */
    public DomainTerm retire() {
        return next(TermStatus.APPROVED, TermStatus.RETIRED, definition);
    }

    private DomainTerm next(TermStatus from, TermStatus to, String meaning) {
        if (status != from) {
            throw new KnowledgeException(Reason.WRONG_STATE, "term " + id + " is " + status + ", not " + from);
        }
        return new DomainTerm(id, taxonomyId, ownership, name, meaning, to);
    }
}
