# knowledge

What words mean: categories, tags, terms and synonyms for Java 25+, with who said it and who may change it.

```xml
<dependency>
    <groupId>io.joshuasalcedo</groupId>
    <artifactId>knowledge</artifactId>
    <version>0.1.0</version>
</dependency>
```

The library holds the **rules**. The **words** are yours: which tags there are, and where they are stored, is up to your
application. It needs no framework and no database.

## Example

```java
var everybody = OwnershipScope.system();
var acme = OwnershipScope.of(new OwnerId("acme"));

var shop = new Taxonomy(new TaxonomyId("shop"), everybody, "Shop");
var color = new FacetDefinition(new FacetId("color"), shop.id(), everybody, "color", "Color",
        TagCardinality.SINGLE, true);
var red = StandardizedTag.of(new TagId("color:red"), color, everybody, "Red");
var blue = StandardizedTag.of(new TagId("color:blue"), color, everybody, "Blue");

// Acme says that "crimson" means Red, and that "sale" means nothing.
var crimson = new Synonym(shop.id(), acme, "crimson", null, Target.of(red.id()));
var sale = new Synonym(shop.id(), acme, "sale", null, null);

var vocabulary = Vocabulary.of(shop)
        .facets(List.of(color))
        .tags(List.of(red, blue))
        .synonyms(List.of(crimson, sale))
        .build();

vocabulary.meaningOf("#Crimson");                     // CLEAR, color:red
vocabulary.meaningOf("sale");                         // NOTHING: somebody decided that
vocabulary.meaningOf("turquoise");                    // UNKNOWN: nobody said anything yet
vocabulary.find("A blue shirt", Instant.now());       // color:blue, found by a rule
vocabulary.check(List.of(Target.of(red.id()), Target.of(blue.id())));   // ONE_TAG_ONLY, twice
```

## What is in it

| Package | What |
|---|---|
| `vocabulary` | `Vocabulary`: a whole taxonomy as one owner sees it. Looks up words, finds them in a text, checks a choice |
| `taxonomy` | `Taxonomy`, `CategoryNode` (a tree), `FacetDefinition` (a kind of tag), `StandardizedTag`, `DomainTerm` (a glossary), `Synonym` |
| `assignment` | `TagAssignment`: what was said about something, by whom, how sure they were, and whether a person agreed |
| `ownership` | `OwnershipScope`: everybody's, or one owner's |

Everything is immutable and checks itself when it is made. What is wrong throws a `KnowledgeException`, whose `reason()`
says which kind of rule was broken.

## The rules

- **Ownership.** An owner can add to what is everybody's: a tag of their own in a shared facet, or a synonym of their own
  for a shared tag. What is everybody's never points to something of one owner, and a vocabulary never mixes two owners.
- **Tags out of use stay.** `mergeInto` and `deprecate` name the tag to use instead, and old words and old choices lead
  to it.
- **Synonyms** lead to a category, a tag or a term, or to nothing. They can hold for one source only, such as a website.
  The owner's synonyms win over everybody's, one for the source wins over one for everywhere, and any synonym wins over
  a name.
- **Unclear words are said to be unclear.** If a word could be two tags, `meaningOf` gives both, and `find` marks them as
  needing a review.
- **Words are the same** if they differ only in case, spaces, dashes, underscores, apostrophes, or a `#` before them. In a
  text, a word counts only as a whole word, and not inside a longer one that is found too.
  `Vocabulary.wordKey(word)` gives the key to compare words by.
- **Suggestions** by a rule or an AI can wait for a person, who approves or rejects them. What a person said counts at
  once.

## Storing it

Every type is a record, so load the values from your tables and call the constructor. Ids are texts, so UUIDs and names
such as `color:red` both work. A `Vocabulary` is safe to keep and to share between threads: build a new one after a
change.

`TagAssignment` does not say what the tag was given to. Keep that beside it, so that it can be anything.

## Building

```shell
mvn verify
```

This runs the tests and builds the sources and Javadoc. Pushing a tag such as `v0.1.0` publishes that version to Maven
Central.

## License

[Apache License 2.0](LICENSE)
