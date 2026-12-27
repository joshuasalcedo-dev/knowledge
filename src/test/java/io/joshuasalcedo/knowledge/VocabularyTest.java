package io.joshuasalcedo.knowledge;

import static io.joshuasalcedo.knowledge.Shop.*;
import static org.junit.jupiter.api.Assertions.*;

import io.joshuasalcedo.knowledge.assignment.*;
import io.joshuasalcedo.knowledge.taxonomy.*;
import io.joshuasalcedo.knowledge.vocabulary.*;
import io.joshuasalcedo.knowledge.vocabulary.Meaning.Clarity;
import io.joshuasalcedo.knowledge.vocabulary.Violation.Rule;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.stream.IntStream;

class VocabularyTest {

    private static List<Target> found(Vocabulary vocabulary, String text) {
        return vocabulary.find(text, NOW).stream().map(TagAssignment::target).toList();
    }

    private static List<Rule> broken(Vocabulary vocabulary, Target... chosen) {
        return vocabulary.check(List.of(chosen)).stream().map(Violation::rule).toList();
    }

    private static String problem(Vocabulary.Builder builder) {
        return assertThrows(KnowledgeException.class, builder::build).getMessage();
    }

    // ---- words

    @ParameterizedTest
    @ValueSource(strings = {"Big cat", "big-cat", "BIG_CAT", "#BigCat", " bigcat ", "Ｂｉｇ　Ｃａｔ", "animal:big cat"})
    void knowsAWordHoweverItIsWritten(String word) {
        assertEquals(List.of(target(BIG_CAT)), shop().build().meaningOf(word).targets());
    }

    @Test
    void theSameWordHasTheSameKey() {
        assertEquals(Vocabulary.wordKey("big dog"), Vocabulary.wordKey("#BigDog"));
        assertEquals(Vocabulary.wordKey("big dog"), Vocabulary.wordKey("big-dog"));
        assertNotEquals(Vocabulary.wordKey("big dog"), Vocabulary.wordKey("big cat"));
    }

    @Test
    void keepsWordsApartThatDifferInMoreThanSpaces() {
        StandardizedTag c = tag(ANIMAL, "C", ALL);
        StandardizedTag cpp = tag(ANIMAL, "C++", ALL);
        Vocabulary vocabulary = shop().tags(List.of(c, cpp)).build();

        assertEquals(List.of(target(c)), vocabulary.meaningOf("c").targets());
        assertEquals(List.of(target(cpp)), vocabulary.meaningOf("c++").targets());
    }

    @Test
    void aNameThatMeansTooManyThingsNeedsItsKey() {
        Vocabulary vocabulary = shop().build();

        assertEquals(Clarity.UNKNOWN, vocabulary.meaningOf("big").clarity());
        assertEquals(List.of(target(BIG)), vocabulary.meaningOf("size:big").targets());
        assertEquals("size:Big", vocabulary.keyOf(BIG));
    }

    @Test
    void theClosestSynonymWins() {
        Vocabulary vocabulary = shop().synonyms(List.of(
                synonym(ALL, "ruby", null, RED),
                synonym(ALL, "ruby", "zoo", DOG),
                synonym(ACME, "Ruby", null, BLUE),
                synonym(ACME, "ruby", "stones", null))).build();

        assertEquals(List.of(target(BLUE)), vocabulary.meaningOf("ruby").targets());
        assertEquals(List.of(target(BLUE)), vocabulary.meaningOf("ruby", "zoo").targets());
        assertEquals(Clarity.NOTHING, vocabulary.meaningOf("ruby", "stones").clarity());
        assertTrue(vocabulary.meaningOf("ruby", "stones").isKnown());
        assertFalse(vocabulary.meaningOf("emerald").isKnown());

        assertEquals(1, vocabulary.find("a ruby", "zoo", NOW).size());
        assertEquals(List.of(), vocabulary.find("a ruby", "stones", NOW));
    }

    @Test
    void aSynonymWinsOverAName() {
        Vocabulary vocabulary = shop().synonyms(List.of(synonym(ACME, "red", null, null))).build();

        assertEquals(Clarity.NOTHING, vocabulary.meaningOf("Red").clarity());
        assertEquals(List.of(), found(vocabulary, "a red one"));
    }

    @Test
    void saysWhenAWordIsUnclear() {
        StandardizedTag rose = tag(COLOR, "Rose", ALL);
        StandardizedTag other = tag(ANIMAL, "Rose", ACME);
        Vocabulary vocabulary = shop().tags(List.of(rose, other)).build();

        assertEquals(Clarity.UNCLEAR, vocabulary.meaningOf("rose").clarity());
        List<TagAssignment> found = vocabulary.find("a rose", NOW);
        assertEquals(2, found.size());
        assertTrue(found.stream().allMatch(it -> it.review() == ReviewStatus.NEEDS_REVIEW));
    }

    @Test
    void aCategoryAndATagOfTheSameNameAreBothClear() {
        Vocabulary vocabulary = shop().categories(List.of(category("dog", null, "Dog"))).build();

        assertEquals(Clarity.CLEAR, vocabulary.meaningOf("dog").clarity());
        assertEquals(2, vocabulary.meaningOf("dog").targets().size());
        assertTrue(vocabulary.find("dog", NOW).stream().allMatch(TagAssignment::counts));
    }

    // ---- tags out of use

    @Test
    void aMergedTagLeadsToTheOneInUse() {
        StandardizedTag scarlet = tag(COLOR, "Scarlet", ALL);
        StandardizedTag cherry = tag(COLOR, "Cherry", ALL);
        Vocabulary vocabulary = shop()
                .tags(List.of(cherry.mergeInto(scarlet), scarlet.mergeInto(RED)))
                .synonyms(List.of(synonym(ALL, "cerise", null, cherry))).build();

        assertEquals(RED, vocabulary.current(cherry.id()).orElseThrow());
        assertEquals(List.of(target(RED)), vocabulary.meaningOf("cherry").targets());
        assertEquals(List.of(target(RED)), vocabulary.meaningOf("cerise").targets());
        assertEquals(List.of(target(RED)), found(vocabulary, "cherry, scarlet and red"));
        // Three names of one tag are one choice.
        assertEquals(List.of(), broken(vocabulary, target(cherry), target(scarlet), target(RED)));
    }

    @Test
    void aTagWithoutAReplacementIsGone() {
        StandardizedTag old = tag(COLOR, "Beige", ALL).deprecate();
        Vocabulary vocabulary = shop().tags(List.of(old)).build();

        assertEquals(Clarity.UNKNOWN, vocabulary.meaningOf("beige").clarity());
        assertTrue(vocabulary.current(old.id()).isEmpty());
        assertTrue(vocabulary.tag(old.id()).isPresent());
        assertEquals(List.of(Rule.RETIRED), broken(vocabulary, target(old)));
    }

    // ---- texts

    @Test
    void findsWholeWordsInTheOrderOfTheText() {
        Vocabulary vocabulary = shop().build();

        assertEquals(List.of(target(DOG), target(RED)), found(vocabulary, "My DOG (red)."));
        assertEquals(List.of(), found(vocabulary, "hotdog, redo, dog_house"));
        assertEquals(List.of(), found(vocabulary, ""));
        // A letter written with a separate accent does not end a word.
        assertEquals(List.of(), found(vocabulary, "dogx\u0301 redq\u0323"));
    }

    @Test
    void theLongerWordWins() {
        StandardizedTag cat = tag(ANIMAL, "Cat", ALL);
        Vocabulary vocabulary = shop().tags(List.of(cat)).build();

        assertEquals(List.of(target(BIG_CAT)), found(vocabulary, "a big-cat"));
        assertEquals(List.of(target(cat), target(BIG_CAT)), found(vocabulary, "a cat and a big   cat"));
    }

    @Test
    void readsALongTextWithManyWordsQuickly() {
        List<StandardizedTag> many = IntStream.range(0, 5_000).mapToObj(i -> tag(ANIMAL, "animal " + i, ALL)).toList();
        Vocabulary vocabulary = shop().tags(many).build();
        String text = "nothing to see here ".repeat(20_000) + "animal 4999";

        assertTimeout(java.time.Duration.ofSeconds(10),
                () -> assertEquals(List.of(target(many.getLast())), found(vocabulary, text)));
    }

    // ---- categories, terms and choices

    @Test
    void onlyACategoryWithoutOthersBelowItIsChosen() {
        Vocabulary vocabulary = shop()
                .categories(List.of(category("shoes", "shop", "Shoes"), category("shop", null, "Shop"))).build();
        CategoryNodeId shoes = new CategoryNodeId("shoes");
        CategoryNodeId top = new CategoryNodeId("shop");

        assertEquals("/shop/shoes", vocabulary.pathOf(shoes));
        assertTrue(vocabulary.isLeaf(shoes));
        assertFalse(vocabulary.isLeaf(top));
        assertEquals(List.of(Target.of(shoes)), found(vocabulary, "a shop for shoes"));
        assertEquals(List.of(Rule.NOT_A_LEAF), broken(vocabulary, Target.of(top), Target.of(shoes)));
    }

    @Test
    void onlyAnApprovedTermIsUsed() {
        DomainTerm approved = term("Return", TermStatus.APPROVED);
        DomainTerm proposed = term("Refund", TermStatus.PROPOSED);
        Vocabulary vocabulary = shop().terms(List.of(approved, proposed)).build();

        assertEquals(List.of(Target.of(approved.id())), found(vocabulary, "return or refund"));
        assertEquals(List.of(Rule.NOT_APPROVED), broken(vocabulary, Target.of(approved.id()), Target.of(proposed.id())));
    }

    @Test
    void checksAChoice() {
        Vocabulary vocabulary = shop().build();

        assertEquals(List.of(), broken(vocabulary, target(RED), target(DOG), target(BIG_CAT)));
        assertEquals(List.of(Rule.ONE_TAG_ONLY, Rule.ONE_TAG_ONLY), broken(vocabulary, target(RED), target(BLUE)));
        assertEquals(List.of(Rule.UNKNOWN, Rule.UNKNOWN, Rule.UNKNOWN), broken(vocabulary,
                Target.of(new TagId("x")), Target.of(new TermId("x")), Target.of(new CategoryNodeId("x"))));
    }

    // ---- what does not fit together

    @Test
    void anOwnerAddsToWhatIsEverybodys() {
        StandardizedTag own = tag(COLOR, "Acme red", ACME);

        assertEquals(List.of(target(own)), found(shop().tags(List.of(own)).build(), "in acme red"));
        assertTrue(problem(shop().tags(List.of(own, tag(COLOR, "Other red", OTHER)))).contains("several owners"));
        // One owner's tag must not decide for everybody.
        assertTrue(problem(shop().tags(List.of(own)).synonyms(List.of(synonym(ALL, "x", null, own))))
                .contains("acme's"));
    }

    @Test
    void refusesCirclesAndUnknownParts() {
        StandardizedTag a = new StandardizedTag(new TagId("a"), TAXONOMY.id(), COLOR.id(), ALL, "A", TagStatus.MERGED,
                new TagId("b"));
        StandardizedTag b = new StandardizedTag(new TagId("b"), TAXONOMY.id(), COLOR.id(), ALL, "B", TagStatus.MERGED,
                new TagId("a"));

        assertTrue(problem(shop().tags(List.of(a, b))).contains("circle"));
        assertTrue(problem(shop().tags(List.of(a))).contains("unknown replacement"));
        assertTrue(problem(shop().tags(List.of(RED))).contains("twice"));
        assertTrue(problem(shop().categories(List.of(category("x", "y", "X"), category("y", "x", "Y"))))
                .contains("circle"));
        assertTrue(problem(shop().categories(List.of(category("x", "y", "X")))).contains("unknown parent"));
        assertTrue(problem(Vocabulary.of(TAXONOMY).tags(List.of(RED))).contains("unknown facet"));
        assertTrue(problem(shop().synonyms(List.of(synonym(ALL, "x", null, tag(COLOR, "Gone", ALL)))))
                .contains("unknown TAG"));
        assertTrue(problem(Vocabulary.of(new Taxonomy(new TaxonomyId("else"), ALL, "Else")).facets(List.of(COLOR)))
                .contains("another taxonomy"));
    }
}
