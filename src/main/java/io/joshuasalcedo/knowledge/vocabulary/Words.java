package io.joshuasalcedo.knowledge.vocabulary;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/** How words are compared. */
final class Words {

    private static final Pattern SPACES = Pattern.compile("[\\s\\p{Z}\\p{Pd}]+");
    /** Sites write "Big Dog" as "big-dog", "big_dog" or "#BigDog". */
    private static final Pattern BETWEEN_WORDS = Pattern.compile("[ _'’]+");

    private Words() {
    }

    /** The text as it is searched: lower case, and one space for every gap or dash. */
    static String spaced(String text) {
        String folded = Normalizer.normalize(text, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT);
        return SPACES.matcher(folded).replaceAll(" ").strip();
    }

    /** The word as it is looked up: also without a # before it, and without what is between its parts. */
    static String key(String word) {
        String spaced = spaced(word);
        String key = BETWEEN_WORDS.matcher(spaced.startsWith("#") ? spaced.substring(1) : spaced).replaceAll("");
        return key.isEmpty() ? spaced : key;
    }
}
