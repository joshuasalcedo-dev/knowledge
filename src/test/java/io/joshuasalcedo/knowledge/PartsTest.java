package io.joshuasalcedo.knowledge;

import static io.joshuasalcedo.knowledge.Shop.*;
import static org.junit.jupiter.api.Assertions.*;

import io.joshuasalcedo.knowledge.KnowledgeException.Reason;
import io.joshuasalcedo.knowledge.assignment.*;
import io.joshuasalcedo.knowledge.ownership.OwnerId;
import io.joshuasalcedo.knowledge.taxonomy.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/** What each part allows on its own. */
class PartsTest {

    static void refused(Reason reason, Executable what) {
        assertEquals(reason, assertThrows(KnowledgeException.class, what).reason());
    }

    @Test
    void onlyTheOwnerChangesSomething() {
        assertTrue(ALL.isVisibleTo(ACME_ID));
        assertTrue(ACME.isVisibleTo(ACME_ID));
        assertFalse(OTHER.isVisibleTo(ACME_ID));

        ACME.requireOwner(ACME_ID);
        refused(Reason.NOT_OWNER, () -> OTHER.requireOwner(ACME_ID));
        refused(Reason.NOT_OWNER, () -> ALL.requireOwner(ACME_ID));
    }

    @Test
    void anIdIsAnyTextButABlankOne() {
        assertEquals("a b", new OwnerId(" a b ").value());
        assertNotEquals(TagId.random(), TagId.random());
        refused(Reason.INVALID, () -> new TagId(" "));
    }

    @Test
    void aTagIsRetiredOnce() {
        StandardizedTag merged = RED.mergeInto(BLUE);

        assertEquals(TagStatus.MERGED, merged.status());
        assertEquals(BLUE.id(), merged.replacedBy());
        assertEquals(TagStatus.ACTIVE, RED.status());
        assertNull(RED.deprecate().replacedBy());
        assertEquals(BLUE.id(), RED.deprecate(BLUE).replacedBy());
        refused(Reason.WRONG_STATE, merged::deprecate);
        refused(Reason.WRONG_STATE, () -> merged.mergeInto(BLUE));
    }

    @Test
    void aReplacementHasToFit() {
        StandardizedTag own = tag(COLOR, "Crimson", ACME);

        assertEquals(RED.id(), own.mergeInto(RED).replacedBy());
        refused(Reason.INVALID, () -> RED.mergeInto(own));
        refused(Reason.INVALID, () -> RED.mergeInto(RED));
        refused(Reason.INVALID, () -> RED.mergeInto(DOG));
        refused(Reason.INVALID, () -> RED.mergeInto(BLUE.deprecate()));
    }

    @Test
    void aTermIsUsedOnlyOnceItIsDefined() {
        DomainTerm term = new DomainTerm(new TermId("x"), TAXONOMY.id(), ALL, "X", "", TermStatus.PROPOSED);

        refused(Reason.INVALID, term::approve);
        refused(Reason.WRONG_STATE, term::retire);
        DomainTerm approved = term.define("A letter").approve();
        assertEquals(TermStatus.APPROVED, approved.status());
        refused(Reason.WRONG_STATE, () -> approved.define("Another"));
        assertEquals(TermStatus.RETIRED, approved.retire().status());
    }

    @Test
    void codesStayClearInKeysAndPaths() {
        refused(Reason.INVALID, () -> category("a/b", null, "A"));
        refused(Reason.INVALID, () -> facet("a:b", TagCardinality.SINGLE, true));
        refused(Reason.INVALID, () -> category("a", "a", "A"));
    }

    @Test
    void aSuggestionCountsOnlyAfterAPersonAgreed() {
        TagAssignment suggested = TagAssignment.suggestion(target(RED), AssignmentSource.LLM, 0.7, NOW);

        assertFalse(suggested.counts());
        TagAssignment approved = suggested.approve("Ann", NOW);
        assertTrue(approved.counts());
        assertEquals("Ann", approved.reviewedBy());
        assertEquals(AssignmentSource.LLM, approved.source());
        refused(Reason.WRONG_STATE, () -> approved.approve("Ann", NOW));

        TagAssignment rejected = approved.reject("Bob", "It is blue", NOW);
        assertFalse(rejected.counts());
        refused(Reason.WRONG_STATE, () -> rejected.reject("Bob", "Again", NOW));
        refused(Reason.WRONG_STATE, () -> rejected.approve("Bob", NOW));
        refused(Reason.INVALID, () -> suggested.reject("Bob", " ", NOW));
    }

    @Test
    void whatAPersonSaysCountsAtOnce() {
        assertTrue(TagAssignment.manual(target(RED), NOW).counts());
        refused(Reason.INVALID, () -> TagAssignment.suggestion(target(RED), AssignmentSource.MANUAL, 1, NOW));
        refused(Reason.INVALID, () -> TagAssignment.suggestion(target(RED), AssignmentSource.LLM, Double.NaN, NOW));
        refused(Reason.INVALID, () -> TagAssignment.suggestion(target(RED), AssignmentSource.LLM, 1.1, NOW));
    }
}
