package io.joshuasalcedo.knowledge.vocabulary;

import io.joshuasalcedo.knowledge.assignment.AssignmentSource;
import io.joshuasalcedo.knowledge.assignment.ReviewStatus;
import io.joshuasalcedo.knowledge.assignment.TagAssignment;
import io.joshuasalcedo.knowledge.taxonomy.Target;
import io.joshuasalcedo.knowledge.taxonomy.TargetKind;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Aho-Corasick automaton over the words of one vocabulary.
 *
 * <p>The trie, its failure links and its outputs are built once and never change (the shared, intrinsic state);
 * {@code text} and {@code now} arrive per call. A scan reads the text once, whatever the size of the vocabulary.
 */
final class TextMatcher {

    private static final int ROOT = 0;
    private static final int NONE = -1;
    private static final double RULE_CONFIDENCE = 1.0;

    /** Goto function: per state, the next state for a character. */
    private final List<Map<Character, Integer>> transitions;
    /** Failure function: the longest proper suffix of a state that is also a prefix of some pattern. */
    private final int[] failure;
    /** Nearest state on the failure path that ends a pattern, or {@code NONE}. */
    private final int[] outputLink;
    /** Length of the pattern that ends in a state, or 0. */
    private final int[] patternLength;
    /** Targets of the pattern that ends in a state. */
    private final List<List<Target>> targets;

    TextMatcher(Map<String, Set<Target>> vocabulary) {
        List<Map<Character, Integer>> edges = new ArrayList<>();
        List<List<Target>> ends = new ArrayList<>();
        List<Integer> lengths = new ArrayList<>();
        edges.add(new HashMap<>());
        ends.add(List.of());
        lengths.add(0);
        for (Map.Entry<String, Set<Target>> entry : vocabulary.entrySet()) {
            String pattern = entry.getKey();
            int state = ROOT;
            for (int i = 0; i < pattern.length(); i++) {
                Integer next = edges.get(state).get(pattern.charAt(i));
                if (next == null) {
                    next = edges.size();
                    edges.get(state).put(pattern.charAt(i), next);
                    edges.add(new HashMap<>());
                    ends.add(List.of());
                    lengths.add(0);
                }
                state = next;
            }
            ends.set(state, List.copyOf(entry.getValue()));
            lengths.set(state, pattern.length());
        }

        int states = edges.size();
        this.failure = new int[states];
        this.outputLink = new int[states];
        this.patternLength = lengths.stream().mapToInt(Integer::intValue).toArray();
        this.targets = List.copyOf(ends);
        outputLink[ROOT] = NONE;

        // Breadth first, so the failure link of a parent is ready before its children need it.
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        for (int child : edges.get(ROOT).values()) {
            failure[child] = ROOT;
            outputLink[child] = NONE;
            queue.add(child);
        }
        while (!queue.isEmpty()) {
            int state = queue.remove();
            for (Map.Entry<Character, Integer> edge : edges.get(state).entrySet()) {
                int child = edge.getValue();
                int fallback = failure[state];
                while (fallback != ROOT && !edges.get(fallback).containsKey(edge.getKey())) {
                    fallback = failure[fallback];
                }
                failure[child] = edges.get(fallback).getOrDefault(edge.getKey(), ROOT);
                outputLink[child] = patternLength[failure[child]] > 0 ? failure[child] : outputLink[failure[child]];
                queue.add(child);
            }
        }
        this.transitions = edges.stream().map(Map::copyOf).toList();
    }

    /** One assignment for everything found, in the order of the text. If several fit equally well, each needs a review. */
    List<TagAssignment> match(String text, Instant now) {
        String normalized = Words.spaced(text);

        Map<TargetKind, Set<Occurrence>> found = new EnumMap<>(TargetKind.class);
        int state = ROOT;
        for (int i = 0; i < normalized.length(); i++) {
            char c = normalized.charAt(i);
            while (state != ROOT && !transitions.get(state).containsKey(c)) {
                state = failure[state];
            }
            state = transitions.get(state).getOrDefault(c, ROOT);
            int end = i + 1;
            for (int hit = patternLength[state] > 0 ? state : outputLink[state]; hit != NONE; hit = outputLink[hit]) {
                int start = end - patternLength[hit];
                if (isWholeWord(normalized, start, end)) {
                    for (Target target : targets.get(hit)) {
                        found.computeIfAbsent(target.kind(), _ -> new LinkedHashSet<>())
                                .add(new Occurrence(start, end, target));
                    }
                }
            }
        }

        // Per target: where it was first accepted, and whether any accepted occurrence was unambiguous.
        Map<Target, Verdict> verdicts = new LinkedHashMap<>();
        found.values().forEach(occurrences -> disambiguate(occurrences, verdicts));
        return verdicts.entrySet().stream()
                .sorted(Map.Entry.comparingByValue(Comparator.comparingInt(Verdict::firstStart)))
                .map(entry -> new TagAssignment(entry.getKey(), AssignmentSource.RULE, RULE_CONFIDENCE,
                        entry.getValue().unambiguous() ? ReviewStatus.APPROVED : ReviewStatus.NEEDS_REVIEW,
                        now, null, null, null))
                .toList();
    }

    /**
     * Applies longest-match within one target type: longer occurrences are decided first, and a shorter one that
     * overlaps an accepted longer one is dropped. Accepted occurrences of equal length that overlap and name
     * different targets are ambiguous.
     */
    private static void disambiguate(Set<Occurrence> occurrences, Map<Target, Verdict> verdicts) {
        TreeMap<Integer, List<Occurrence>> byLength = new TreeMap<>(Comparator.reverseOrder());
        occurrences.forEach(occurrence ->
                byLength.computeIfAbsent(occurrence.length(), _ -> new ArrayList<>()).add(occurrence));

        // Disjoint spans that accepted longer occurrences cover: start -> end.
        TreeMap<Integer, Integer> covered = new TreeMap<>();
        for (List<Occurrence> sameLength : byLength.values()) {
            List<Occurrence> accepted = sameLength.stream()
                    .filter(occurrence -> !overlaps(covered, occurrence))
                    .sorted(Comparator.comparingInt(Occurrence::start))
                    .toList();
            for (int i = 0; i < accepted.size(); i++) {
                Occurrence occurrence = accepted.get(i);
                boolean unambiguous = !hasRival(accepted, i);
                verdicts.merge(
                        occurrence.target(),
                        new Verdict(occurrence.start(), unambiguous),
                        (known, next) -> new Verdict(
                                Math.min(known.firstStart(), next.firstStart()),
                                known.unambiguous() || next.unambiguous()));
            }
            accepted.forEach(occurrence -> cover(covered, occurrence));
        }
    }

    private static boolean hasRival(List<Occurrence> sortedByStart, int index) {
        Occurrence occurrence = sortedByStart.get(index);
        for (int i = index - 1; i >= 0 && sortedByStart.get(i).end() > occurrence.start(); i--) {
            if (!sortedByStart.get(i).target().equals(occurrence.target())) {
                return true;
            }
        }
        for (int i = index + 1; i < sortedByStart.size() && sortedByStart.get(i).start() < occurrence.end(); i++) {
            if (!sortedByStart.get(i).target().equals(occurrence.target())) {
                return true;
            }
        }
        return false;
    }

    private static boolean overlaps(TreeMap<Integer, Integer> covered, Occurrence occurrence) {
        Map.Entry<Integer, Integer> before = covered.lowerEntry(occurrence.end());
        return before != null && before.getValue() > occurrence.start();
    }

    private static void cover(TreeMap<Integer, Integer> covered, Occurrence occurrence) {
        int start = occurrence.start();
        int end = occurrence.end();
        Map.Entry<Integer, Integer> before = covered.floorEntry(start);
        if (before != null && before.getValue() >= start) {
            start = before.getKey();
            end = Math.max(end, before.getValue());
        }
        for (Map.Entry<Integer, Integer> next = covered.ceilingEntry(start);
                next != null && next.getKey() <= end;
                next = covered.ceilingEntry(start)) {
            end = Math.max(end, next.getValue());
            covered.remove(next.getKey());
        }
        covered.put(start, end);
    }

    // Otherwise "rag" would be found inside "storage".
    private static boolean isWholeWord(String text, int start, int end) {
        return (start == 0 || !isWordPart(text.codePointBefore(start)))
                && (end == text.length() || !isWordPart(text.codePointAt(end)));
    }

    private static boolean isWordPart(int c) {
        return Character.isLetterOrDigit(c) || c == '_' || Character.getType(c) == Character.NON_SPACING_MARK;
    }

    private record Occurrence(int start, int end, Target target) {

        int length() {
            return end - start;
        }
    }

    private record Verdict(int firstStart, boolean unambiguous) {
    }
}
