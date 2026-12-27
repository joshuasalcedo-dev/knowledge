package io.joshuasalcedo.knowledge.vocabulary;

import io.joshuasalcedo.knowledge.KnowledgeException;
import io.joshuasalcedo.knowledge.KnowledgeException.Reason;
import io.joshuasalcedo.knowledge.assignment.TagAssignment;
import io.joshuasalcedo.knowledge.internal.Checks;
import io.joshuasalcedo.knowledge.ownership.OwnershipScope;
import io.joshuasalcedo.knowledge.taxonomy.CategoryNode;
import io.joshuasalcedo.knowledge.taxonomy.CategoryNodeId;
import io.joshuasalcedo.knowledge.taxonomy.DomainTerm;
import io.joshuasalcedo.knowledge.taxonomy.FacetDefinition;
import io.joshuasalcedo.knowledge.taxonomy.FacetId;
import io.joshuasalcedo.knowledge.taxonomy.StandardizedTag;
import io.joshuasalcedo.knowledge.taxonomy.Synonym;
import io.joshuasalcedo.knowledge.taxonomy.TagCardinality;
import io.joshuasalcedo.knowledge.taxonomy.TagId;
import io.joshuasalcedo.knowledge.taxonomy.TagStatus;
import io.joshuasalcedo.knowledge.taxonomy.Target;
import io.joshuasalcedo.knowledge.taxonomy.Taxonomy;
import io.joshuasalcedo.knowledge.taxonomy.TaxonomyId;
import io.joshuasalcedo.knowledge.taxonomy.TermId;
import io.joshuasalcedo.knowledge.taxonomy.TermStatus;
import io.joshuasalcedo.knowledge.vocabulary.Meaning.Clarity;
import io.joshuasalcedo.knowledge.vocabulary.Violation.Rule;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

import org.jspecify.annotations.Nullable;

/**
 * A whole taxonomy as one owner sees it: what is everybody's, and what that owner added.
 *
 * <p>It never changes, so it can be kept and shared between threads. Build a new one after a change.
 *
 * <p>If several entries say what a word means, the first of these wins: the owner's synonym for the source, the owner's
 * synonym for everywhere, everybody's synonym for the source, everybody's synonym for everywhere, and last the names
 * themselves. Words are the same if they differ only in case, spaces, dashes, underscores, apostrophes, or a # before
 * them.
 */
public final class Vocabulary {

    private static final int NAMES = 4;

    private final Taxonomy taxonomy;
    private final Map<CategoryNodeId, CategoryNode> categories;
    private final Map<FacetId, FacetDefinition> facets;
    private final Map<TagId, StandardizedTag> tags;
    private final Map<TermId, DomainTerm> terms;
    private final Set<CategoryNodeId> parents = new HashSet<>();
    private final Map<String, List<Entry>> entries = new HashMap<>();
    /** The sources that have words of their own. */
    private final Set<String> sources = new HashSet<>();
    private final Map<String, TextMatcher> matchers = new ConcurrentHashMap<>();

    private Vocabulary(Builder builder) {
        List<String> problems = new ArrayList<>();
        this.taxonomy = builder.taxonomy;
        this.categories = byId(builder.categories, CategoryNode::id, "category", problems);
        this.facets = byId(builder.facets, FacetDefinition::id, "facet", problems);
        this.tags = byId(builder.tags, StandardizedTag::id, "tag", problems);
        this.terms = byId(builder.terms, DomainTerm::id, "term", problems);

        Set<OwnershipScope> owners = new HashSet<>();
        categories.values().forEach(it -> member("category " + it.id(), it.taxonomyId(), it.ownership(), owners, problems));
        facets.values().forEach(it -> member("facet " + it.id(), it.taxonomyId(), it.ownership(), owners, problems));
        tags.values().forEach(it -> member("tag " + it.id(), it.taxonomyId(), it.ownership(), owners, problems));
        terms.values().forEach(it -> member("term " + it.id(), it.taxonomyId(), it.ownership(), owners, problems));
        builder.synonyms.forEach(it ->
                member("synonym " + it.word(), it.taxonomyId(), it.ownership(), owners, problems));
        if (owners.size() > 1) {
            problems.add("it mixes what several owners have");
        }

        categories.values().forEach(it -> checkCategory(it, problems));
        tags.values().forEach(it -> checkTag(it, problems));
        builder.synonyms.forEach(it -> checkSynonym(it, problems));
        if (!problems.isEmpty()) {
            throw new KnowledgeException(Reason.BROKEN_VOCABULARY, problems);
        }

        categories.values().stream().map(CategoryNode::parentId).forEach(it -> {
            if (it != null) {
                parents.add(it);
            }
        });
        index(builder.synonyms);
    }

    /**
     * Starts a vocabulary.
     *
     * @param taxonomy the taxonomy that everything in it belongs to
     * @return the builder
     */
    public static Builder of(Taxonomy taxonomy) {
        return new Builder(taxonomy);
    }

    /**
     * Returns the taxonomy that this is made of.
     *
     * @return the taxonomy
     */
    public Taxonomy taxonomy() {
        return taxonomy;
    }

    /**
     * Finds a category.
     *
     * @param id its id
     * @return the category, or empty if it is not in here
     */
    public Optional<CategoryNode> category(CategoryNodeId id) {
        return Optional.ofNullable(categories.get(id));
    }

    /**
     * Finds a facet.
     *
     * @param id its id
     * @return the facet, or empty if it is not in here
     */
    public Optional<FacetDefinition> facet(FacetId id) {
        return Optional.ofNullable(facets.get(id));
    }

    /**
     * Finds a tag, even one that is out of use. See {@link #current(TagId)} for the one to use.
     *
     * @param id its id
     * @return the tag, or empty if it is not in here
     */
    public Optional<StandardizedTag> tag(TagId id) {
        return Optional.ofNullable(tags.get(id));
    }

    /**
     * Finds a term.
     *
     * @param id its id
     * @return the term, or empty if it is not in here
     */
    public Optional<DomainTerm> term(TermId id) {
        return Optional.ofNullable(terms.get(id));
    }

    /**
     * Finds the tag to use for a tag: itself if it is active, or the one that replaced it.
     *
     * @param id the id of the tag
     * @return the active tag, or empty if there is none
     */
    public Optional<StandardizedTag> current(TagId id) {
        StandardizedTag tag = tags.get(id);
        // Can't loop: that was checked when this was built.
        while (tag != null && tag.status() != TagStatus.ACTIVE) {
            tag = tag.replacedBy() == null ? null : tags.get(tag.replacedBy());
        }
        return Optional.ofNullable(tag);
    }

    /**
     * Returns the key of a tag, such as {@code color:red}.
     *
     * @param tag a tag in here
     * @return the key
     * @throws KnowledgeException if its facet is not in here
     */
    public String keyOf(StandardizedTag tag) {
        FacetDefinition facet = facets.get(tag.facetId());
        Checks.that(facet != null, "facet " + tag.facetId() + " is not in this vocabulary");
        return Checks.present(facet, "facet").code() + ":" + tag.value();
    }

    /**
     * Returns the path of a category, such as {@code /shop/shoes}.
     *
     * @param id the id of the category
     * @return the path
     * @throws KnowledgeException if it is not in here
     */
    public String pathOf(CategoryNodeId id) {
        StringBuilder path = new StringBuilder();
        CategoryNode node = Checks.present(categories.get(id), "category " + id);
        while (node != null) {
            path.insert(0, "/" + node.code());
            node = node.parentId() == null ? null : categories.get(node.parentId());
        }
        return path.toString();
    }

    /**
     * Returns whether something can be put into a category, which is so if there is none below it.
     *
     * @param id the id of the category
     * @return whether it is in here and has none below it
     */
    public boolean isLeaf(CategoryNodeId id) {
        return categories.containsKey(id) && !parents.contains(id);
    }

    /**
     * Returns the key that words are looked up by. Words with the same key are the same word, such as {@code #BigDog},
     * {@code big-dog} and {@code big dog}.
     *
     * @param word the word
     * @return its key, for comparing words and not for showing it
     */
    public static String wordKey(String word) {
        return Words.key(word);
    }

    /**
     * Says what a word means everywhere.
     *
     * @param word the word
     * @return its meaning
     */
    public Meaning meaningOf(String word) {
        return meaning(Words.key(word), null);
    }

    /**
     * Says what a word means at one source, such as a website.
     *
     * @param word   the word
     * @param source where it was found
     * @return its meaning
     */
    public Meaning meaningOf(String word, String source) {
        return meaning(Words.key(word), Checks.text(source, "source"));
    }

    /**
     * Finds everything in a text that this vocabulary has a word for.
     *
     * <p>A word counts only as a whole word, and not inside a longer one that is found too.
     *
     * @param text the text
     * @param now  when it was read
     * @return one assignment for each thing found, in the order of the text; those that are unclear need a review
     */
    public List<TagAssignment> find(String text, Instant now) {
        return matcher("").match(text, Checks.present(now, "now"));
    }

    /**
     * Finds everything in a text of one source that this vocabulary has a word for.
     *
     * @param text   the text
     * @param source where the text was found
     * @param now    when it was read
     * @return as {@link #find(String, Instant)}
     */
    public List<TagAssignment> find(String text, String source, Instant now) {
        String known = Checks.text(source, "source");
        return matcher(sources.contains(known) ? known : "").match(text, Checks.present(now, "now"));
    }

    /**
     * Checks a choice of categories, tags and terms for one thing. It never throws for a wrong choice.
     *
     * @param chosen everything that was chosen, for that one thing
     * @return what is wrong with it; empty if nothing is
     */
    public List<Violation> check(Collection<Target> chosen) {
        List<Violation> violations = new ArrayList<>();
        // The tags of each facet: the one to use, and what was chosen for it.
        Map<FacetId, Map<TagId, List<Target>>> ofFacet = new LinkedHashMap<>();
        for (Target target : new LinkedHashSet<>(chosen)) {
            switch (target.kind()) {
                case CATEGORY -> {
                    var id = new CategoryNodeId(target.id());
                    if (!categories.containsKey(id)) {
                        violations.add(unknown(target));
                    } else if (!isLeaf(id)) {
                        violations.add(new Violation(Rule.NOT_A_LEAF, target, "choose one of the categories below it"));
                    }
                }
                case TAG -> {
                    var id = new TagId(target.id());
                    if (!tags.containsKey(id)) {
                        violations.add(unknown(target));
                    } else {
                        current(id).ifPresentOrElse(
                                tag -> ofFacet.computeIfAbsent(tag.facetId(), _ -> new LinkedHashMap<>())
                                        .computeIfAbsent(tag.id(), _ -> new ArrayList<>())
                                        .add(target),
                                () -> violations.add(new Violation(Rule.RETIRED, target, "the tag is out of use")));
                    }
                }
                case TERM -> {
                    DomainTerm term = terms.get(new TermId(target.id()));
                    if (term == null) {
                        violations.add(unknown(target));
                    } else if (term.status() != TermStatus.APPROVED) {
                        violations.add(new Violation(Rule.NOT_APPROVED, target, "the term is " + term.status()));
                    }
                }
            }
        }
        ofFacet.forEach((id, chosenTags) -> {
            FacetDefinition facet = facets.get(id);
            if (facet != null && facet.cardinality() == TagCardinality.SINGLE && chosenTags.size() > 1) {
                chosenTags.values().stream().flatMap(List::stream).forEach(it -> violations.add(
                        new Violation(Rule.ONE_TAG_ONLY, it, facet.name() + " allows one tag only")));
            }
        });
        return List.copyOf(violations);
    }

    private static Violation unknown(Target target) {
        return new Violation(Rule.UNKNOWN, target, "it is not in this vocabulary");
    }

    // ---- looking up words

    private Meaning meaning(String key, @Nullable String source) {
        int best = Integer.MAX_VALUE;
        Set<Target> targets = new LinkedHashSet<>();
        boolean nothing = false;
        for (Entry entry : entries.getOrDefault(key, List.of())) {
            if ((entry.source() != null && !entry.source().equals(source)) || entry.rank() > best) {
                continue;
            }
            if (entry.rank() < best) {
                best = entry.rank();
                targets.clear();
                nothing = false;
            }
            if (entry.target() == null) {
                nothing = true;
            } else {
                targets.add(entry.target());
            }
        }
        if (targets.isEmpty()) {
            return new Meaning(nothing ? Clarity.NOTHING : Clarity.UNKNOWN, List.of());
        }
        long kinds = targets.stream().map(Target::kind).distinct().count();
        return new Meaning(kinds == targets.size() ? Clarity.CLEAR : Clarity.UNCLEAR, List.copyOf(targets));
    }

    private void index(List<Synonym> synonyms) {
        for (Synonym synonym : synonyms) {
            int rank = (synonym.ownership().isSystem() ? 2 : 0) + (synonym.source() == null ? 1 : 0);
            Target target = synonym.target();
            if (target == null) {
                add(synonym.word(), new Entry(rank, synonym.source(), null, Words.spaced(synonym.word())));
            } else {
                // A synonym of something out of use says nothing.
                usable(target).ifPresent(it ->
                        add(synonym.word(), new Entry(rank, synonym.source(), it, Words.spaced(synonym.word()))));
            }
            if (synonym.source() != null) {
                sources.add(synonym.source());
            }
        }
        categories.values().forEach(it -> name(it.label(), Target.of(it.id())));
        terms.values().forEach(it -> name(it.name(), Target.of(it.id())));
        for (StandardizedTag tag : tags.values()) {
            name(keyOf(tag), Target.of(tag.id()));
            if (Checks.present(facets.get(tag.facetId()), "facet").matchByName()) {
                name(tag.value(), Target.of(tag.id()));
            }
        }
    }

    private void name(String name, Target target) {
        usable(target).ifPresent(it -> add(name, new Entry(NAMES, null, it, Words.spaced(name))));
    }

    private void add(String word, Entry entry) {
        entries.computeIfAbsent(Words.key(word), _ -> new ArrayList<>()).add(entry);
    }

    /** What to use for something, or empty if it is out of use. */
    private Optional<Target> usable(Target target) {
        return switch (target.kind()) {
            case CATEGORY -> isLeaf(new CategoryNodeId(target.id())) ? Optional.of(target) : Optional.empty();
            case TAG -> current(new TagId(target.id())).map(it -> Target.of(it.id()));
            case TERM -> term(new TermId(target.id()))
                    .filter(it -> it.status() == TermStatus.APPROVED).map(it -> target);
        };
    }

    private TextMatcher matcher(String source) {
        return matchers.computeIfAbsent(source, it -> {
            Map<String, Set<Target>> words = new LinkedHashMap<>();
            entries.forEach((key, all) -> {
                List<Target> targets = meaning(key, it.isEmpty() ? null : it).targets();
                if (!targets.isEmpty()) {
                    all.stream()
                            .filter(entry -> entry.source() == null || entry.source().equals(it))
                            .forEach(entry -> words.put(entry.text(), new LinkedHashSet<>(targets)));
                }
            });
            return new TextMatcher(words);
        });
    }

    // ---- checking that the parts fit together

    private static <K, V> Map<K, V> byId(List<V> all, Function<V, K> id, String what, List<String> problems) {
        Map<K, V> found = new LinkedHashMap<>();
        for (V one : all) {
            if (found.putIfAbsent(id.apply(one), one) != null) {
                problems.add(what + " " + id.apply(one) + " is there twice");
            }
        }
        return found;
    }

    private void member(
            String what, TaxonomyId of, OwnershipScope ownership, Set<OwnershipScope> owners, List<String> problems) {
        if (!of.equals(taxonomy.id())) {
            problems.add(what + " is of another taxonomy");
        }
        if (!ownership.mayPointTo(taxonomy.ownership())) {
            problems.add(what + " is " + ownership + ", but the taxonomy is " + taxonomy.ownership());
        }
        if (!ownership.isSystem()) {
            owners.add(ownership);
        }
    }

    private void checkCategory(CategoryNode node, List<String> problems) {
        if (node.parentId() == null) {
            return;
        }
        CategoryNode parent = categories.get(node.parentId());
        if (parent == null) {
            problems.add("category " + node.id() + " has an unknown parent " + node.parentId());
        } else if (!node.ownership().mayPointTo(parent.ownership())) {
            problems.add("category " + node.id() + " is below one that is " + parent.ownership());
        }
        if (loops(node, it -> it.parentId() == null ? null : categories.get(it.parentId()))) {
            problems.add("the parents of category " + node.id() + " form a circle");
        }
    }

    private void checkTag(StandardizedTag tag, List<String> problems) {
        FacetDefinition facet = facets.get(tag.facetId());
        if (facet == null) {
            problems.add("tag " + tag.id() + " has an unknown facet " + tag.facetId());
        } else if (!tag.ownership().mayPointTo(facet.ownership())) {
            problems.add("tag " + tag.id() + " is in a facet that is " + facet.ownership());
        }
        if (tag.replacedBy() == null) {
            return;
        }
        StandardizedTag replacement = tags.get(tag.replacedBy());
        if (replacement == null) {
            problems.add("tag " + tag.id() + " has an unknown replacement " + tag.replacedBy());
        } else if (!replacement.facetId().equals(tag.facetId())) {
            problems.add("tag " + tag.id() + " is replaced by one of another facet");
        } else if (!tag.ownership().mayPointTo(replacement.ownership())) {
            problems.add("tag " + tag.id() + " is replaced by one that is " + replacement.ownership());
        }
        if (loops(tag, it -> it.replacedBy() == null ? null : tags.get(it.replacedBy()))) {
            problems.add("the replacements of tag " + tag.id() + " form a circle");
        }
    }

    private void checkSynonym(Synonym synonym, List<String> problems) {
        Target target = synonym.target();
        if (target == null) {
            return;
        }
        Optional<OwnershipScope> owner = switch (target.kind()) {
            case CATEGORY -> category(new CategoryNodeId(target.id())).map(CategoryNode::ownership);
            case TAG -> tag(new TagId(target.id())).map(StandardizedTag::ownership);
            case TERM -> term(new TermId(target.id())).map(DomainTerm::ownership);
        };
        if (owner.isEmpty()) {
            problems.add("synonym " + synonym.word() + " leads to an unknown " + target.kind() + " " + target.id());
        } else if (!synonym.ownership().mayPointTo(owner.get())) {
            problems.add("synonym " + synonym.word() + " leads to something that is " + owner.get());
        }
    }

    private static <T> boolean loops(T start, Function<T, @Nullable T> next) {
        Set<T> seen = new HashSet<>();
        for (T at = start; at != null; at = next.apply(at)) {
            if (!seen.add(at)) {
                return true;
            }
        }
        return false;
    }

    /** One way to read a word; a lower rank wins. {@code text} is how the word looks in a text. */
    private record Entry(int rank, @Nullable String source, @Nullable Target target, String text) {
    }

    /** Collects the parts of a {@link Vocabulary}. */
    public static final class Builder {

        private final Taxonomy taxonomy;
        private final List<CategoryNode> categories = new ArrayList<>();
        private final List<FacetDefinition> facets = new ArrayList<>();
        private final List<StandardizedTag> tags = new ArrayList<>();
        private final List<DomainTerm> terms = new ArrayList<>();
        private final List<Synonym> synonyms = new ArrayList<>();

        private Builder(Taxonomy taxonomy) {
            this.taxonomy = Checks.present(taxonomy, "taxonomy");
        }

        /**
         * Adds categories.
         *
         * @param more the categories
         * @return this builder
         */
        public Builder categories(Collection<CategoryNode> more) {
            categories.addAll(more);
            return this;
        }

        /**
         * Adds facets.
         *
         * @param more the facets
         * @return this builder
         */
        public Builder facets(Collection<FacetDefinition> more) {
            facets.addAll(more);
            return this;
        }

        /**
         * Adds tags. Those out of use belong here too, so that they lead to their replacements.
         *
         * @param more the tags
         * @return this builder
         */
        public Builder tags(Collection<StandardizedTag> more) {
            tags.addAll(more);
            return this;
        }

        /**
         * Adds terms.
         *
         * @param more the terms
         * @return this builder
         */
        public Builder terms(Collection<DomainTerm> more) {
            terms.addAll(more);
            return this;
        }

        /**
         * Adds synonyms.
         *
         * @param more the synonyms
         * @return this builder
         */
        public Builder synonyms(Collection<Synonym> more) {
            synonyms.addAll(more);
            return this;
        }

        /**
         * Checks that everything fits together, and builds the vocabulary.
         *
         * @return the vocabulary
         * @throws KnowledgeException with everything that does not fit: unknown ids, circles, several owners, or
         *                            something of everybody's that points to something of one owner
         */
        public Vocabulary build() {
            return new Vocabulary(this);
        }
    }
}
