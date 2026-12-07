
package io.github.coderodde.data.mining.frequentitemsets;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Implements the Apriori algorithm for mining frequent itemsets from a
 * transaction database.
 * <p>
 * The algorithm relies on the Apriori principle (also known as the
 * downward-closure property of support): every nonempty subset of a
 * frequent itemset must itself be frequent. Equivalently, no superset
 * of an infrequent itemset can be frequent.
 * <p>
 * The algorithm proceeds in a breadth-first manner with respect to
 * itemset cardinality. Starting with frequent singleton itemsets, it
 * repeatedly performs the following steps:
 * <ol>
 *   <li>Generates candidate itemsets by joining frequent itemsets
 *       from the previous iteration.</li>
 *   <li>Prunes candidates having at least one infrequent subset.</li>
 *   <li>Computes the support counts of the remaining candidates.</li>
 *   <li>Retains the candidates satisfying the minimum support
 *       threshold.</li>
 * </ol>
 * The algorithm terminates when no further frequent itemsets can be
 * discovered.
 * <p>
 * This implementation employs lexicographic candidate generation,
 * hash-based subset membership testing, and early termination of
 * support counting for candidates that cannot reach the minimum
 * support count.
 *
 * @param <I> the item type, whose natural ordering must be consistent
 *            with equality.
 */
public final class AprioriFrequentItemsetMiner<I extends Comparable<? super I>>
               implements FrequentItemsetMiner<I> {

    /**
     * Mines all nonempty frequent itemsets occurring in the input
     * transaction database and satisfying the specified minimum
     * support threshold.
     *
     * @param database       the transaction database.
     * @param minimumSupport the minimum relative support threshold.
     *
     * @return the frequent itemsets, their support counts, the minimum
     *         support threshold, and the number of transactions in
     *         the database.
     *
     * @throws NullPointerException if either argument is {@code null}.
     * @throws IllegalArgumentException if the database is empty.
     */
    @Override
    public FrequentItemSetData<I> mine(ItemSetList<I> database,
                                       MinimumSupport minimumSupport) {

        Objects.requireNonNull(database);
        Objects.requireNonNull(minimumSupport);

        if (database.isEmpty()) {
            throw new IllegalArgumentException("The input database is empty.");
        }

        int transactionCount = database.size();

        // Convert the relative support threshold to an absolute
        // support count. This avoids repeated floating-point divisions
        // during support counting.
        int minimumSupportCount = (int) Math.ceil(minimumSupport.value() *
                                                  transactionCount);

        // Floating-point multiplication may round an integral
        // mathematical result slightly upward, causing Math.ceil()
        // to produce an excessively large support count.
        //
        // Check whether the preceding integer already satisfies
        // the original relative support threshold.
        if (minimumSupportCount > 0 && (double) (minimumSupportCount - 1)
                                       / transactionCount >= minimumSupport.value()) {
            minimumSupportCount--;
        }

        // Maps each discovered frequent itemset to its absolute
        // support count.
        Map<ItemSet<I>, Integer> supportCountMap = new HashMap<>();

        // Construct L_1, the collection of frequent singleton itemsets.
        ItemSetList<I> current = findFrequentItems(database,
                                                   supportCountMap,
                                                   minimumSupportCount);

        // Accumulates frequent itemsets of all cardinalities.
        ItemSetList<I> result = new ItemSetList<>();

        // At the beginning of each iteration, 'current' contains L_k,
        // the collection of all frequent itemsets of cardinality k.
        while (!current.isEmpty()) {
            result.addItemSetList(current);

            // Generate C_(k+1) from L_k using the Apriori join
            // and pruning operations.
            ItemSetList<I> candidates = generateCandidates(current);

            // No larger frequent itemsets can exist if candidate
            // generation produces an empty collection.
            if (candidates.isEmpty()) {
                break;
            }

            // Obtain L_(k+1) by counting the support of each
            // candidate and discarding infrequent candidates.
            current = countSupport(database,
                                   candidates,
                                   supportCountMap,
                                   minimumSupportCount);
        }

        return new FrequentItemSetData<>(result,
                                         supportCountMap,
                                         minimumSupport,
                                         transactionCount);
    }

    /**
     * Discovers all frequent singleton itemsets in the transaction
     * database.
     * <p>
     * Each transaction is scanned once, accumulating the number of
     * transactions containing each distinct item. Items satisfying
     * the minimum support count are converted to singleton itemsets.
     *
     * @param database            the transaction database.
     * @param supportCountMap     the map in which the support counts
     *                            of frequent singleton itemsets
     *                            are stored.
     * @param minimumSupportCount the minimum absolute support count.
     *
     * @return the collection of frequent singleton itemsets.
     */
    private ItemSetList<I>
        findFrequentItems(ItemSetList<I> database,
                          Map<ItemSet<I>, Integer> supportCountMap,
                          int minimumSupportCount) {

        Map<I, Integer> counts = new HashMap<>();

        // Since each transaction is a set, an item contributes
        // at most one unit to its support count per transaction.
        for (ItemSet<I> transaction : database) {
            for (I item : transaction) {
                counts.merge(item, 1, Integer::sum);
            }
        }

        ItemSetList<I> result = new ItemSetList<>();

        // Retain only the items satisfying the minimum support count.
        for (Map.Entry<I, Integer> entry : counts.entrySet()) {
            int count = entry.getValue();

            if (count >= minimumSupportCount) {
                ItemSet<I> itemset = new ItemSet<>(entry.getKey());

                result.addItemSet(itemset);
                supportCountMap.put(itemset, count);
            }
        }

        return result;
    }

    /**
     * Generates candidate itemsets of cardinality {@code k + 1}
     * from frequent itemsets of cardinality {@code k}.
     * <p>
     * Two frequent itemsets are joined if their sorted representations
     * share the same prefix of length {@code k - 1}. The resulting
     * candidate is retained only if all of its subsets of cardinality
     * {@code k} are frequent.
     * <p>
     * Lexicographic ordering places itemsets sharing a common prefix
     * into contiguous groups, allowing the inner loop to terminate
     * as soon as the prefix changes.
     *
     * @param itemsetList the collection of distinct frequent itemsets
     *                    of the same positive cardinality.
     *
     * @return the candidate itemsets surviving the Apriori pruning
     *         step.
     */
    private ItemSetList<I> generateCandidates(ItemSetList<I> itemsetList) {

        List<List<I>> lists    = new ArrayList<>(itemsetList.size());
        Set<ItemSet<I>> lookup = new HashSet<>();

        // Convert each itemset to a canonical sorted representation
        // and construct a hash table for efficient subset membership
        // testing.
        for (ItemSet<I> itemset : itemsetList) {
            List<I> list = new ArrayList<>(itemset.size());

            itemset.forEach(list::add);
            list.sort(null);

            lists.add(list);
            lookup.add(itemset);
        }

        // Group itemsets with identical prefixes by sorting their
        // canonical representations lexicographically.
        lists.sort(this::compareLists);

        ItemSetList<I> result = new ItemSetList<>();

        int size = lists.size();

        for (int i = 0; i < size; ++i) {
            List<I> first = lists.get(i);

            for (int j = i + 1; j < size; ++j) {
                List<I> second = lists.get(j);

                // APRIORI JOIN STEP:
                //
                // Join two k-itemsets only if their first k - 1
                // items are identical.
                //
                // Since the lists are lexicographically sorted,
                // all subsequent lists will have a different prefix
                // once a mismatch is encountered.
                if (!haveSamePrefix(first, second)) {
                    break;
                }

                List<I> merged = new ArrayList<>(first.size() + 1);

                // For example:
                //
                // first:  [a, b, c]
                // second: [a, b, d]
                // merged: [a, b, c, d]
                //
                // Lexicographic ordering guarantees that the last
                // item of 'second' is greater than the last item
                // of 'first'.
                merged.addAll(first);
                merged.add(second.getLast());

                // APRIORI PRUNING STEP:
                //
                // If any immediate subset of the candidate is
                // infrequent, the candidate cannot be frequent.
                if (!allSubsetsFrequent(merged, lookup)) {
                    continue;
                }

                ItemSet<I> candidate = new ItemSet<>(merged.size());

                merged.forEach(candidate::add);
                result.addItemSet(candidate);
            }
        }

        return result;
    }

    /**
     * Checks whether two equally sized, nonempty lists share the
     * same prefix consisting of all but their last items.
     * <p>
     * For singleton lists, the prefix is empty, and this method
     * always returns {@code true}.
     *
     * @param first  the first list.
     * @param second the second list.
     *
     * @return {@code true} if the prefixes are equal;
     *         {@code false} otherwise.
     */
    private boolean haveSamePrefix(List<I> first,
                                   List<I> second) {

        int prefixLength = first.size() - 1;

        for (int i = 0; i < prefixLength; ++i) {
            if (!first.get(i).equals(second.get(i))) {
                return false;
            }
        }

        return true;
    }

    /**
     * Checks whether all immediate subsets of the candidate itemset
     * are frequent.
     * <p>
     * An immediate subset is obtained by removing exactly one item
     * from the candidate. It is sufficient to check immediate
     * subsets because the downward-closure property guarantees
     * the frequency of their smaller nonempty subsets.
     * <p>
     * The last two immediate subsets need not be checked explicitly:
     * they correspond to the two known frequent itemsets from which
     * the candidate was generated.
     *
     * @param candidate the sorted candidate itemset generated by
     *                  joining two frequent itemsets.
     * @param lookup    the set containing all frequent itemsets
     *                  from the previous iteration.
     *
     * @return {@code true} if all immediate subsets are frequent;
     *         {@code false} otherwise.
     */
    private boolean allSubsetsFrequent(List<I> candidate,
                                       Set<ItemSet<I>> lookup) {
        int size = candidate.size();

        // Skip the last two omissions because the corresponding
        // subsets are precisely the two frequent parent itemsets.
        //
        // For example, given the candidate {a, b, c, d} generated
        // from {a, b, c} and {a, b, d}, only the following subsets
        // need to be checked:
        //
        // {b, c, d}
        // {a, c, d}
        for (int omitted = 0; omitted < size - 2; ++omitted) {
            ItemSet<I> subset = new ItemSet<>(size - 1);

            // Construct the subset by copying every item except
            // the item at the omitted index.
            for (int i = 0; i < size; ++i) {
                if (i != omitted) {
                    subset.add(candidate.get(i));
                }
            }

            // A single infrequent subset is sufficient to reject
            // the entire candidate.
            if (!lookup.contains(subset)) {
                return false;
            }
        }

        return true;
    }

    /**
     * Compares two lists lexicographically using the natural
     * ordering of their items.
     * <p>
     * If one list is a proper prefix of the other, the shorter
     * list is considered lexicographically smaller.
     *
     * @param first  the first list.
     * @param second the second list.
     *
     * @return a negative integer, zero, or a positive integer if
     *         the first list is lexicographically smaller than,
     *         equal to, or greater than the second list,
     *         respectively.
     */
    private int compareLists(List<I> first,
                             List<I> second) {

        int length = Math.min(first.size(), second.size());

        // The first pair of unequal items determines the
        // lexicographic ordering.
        for (int i = 0; i < length; ++i) {
            int cmp = first.get(i).compareTo(second.get(i));

            if (cmp != 0) {
                return cmp;
            }
        }

        // If the common prefix is identical, compare list lengths.
        return Integer.compare(first.size(), second.size());
    }

    /**
     * Computes the support counts of candidate itemsets and retains
     * those that occur in the database and satisfy the minimum
     * support count.
     * <p>
     * For each candidate, the transaction database is scanned to
     * determine how many transactions contain every item in the
     * candidate.
     * <p>
     * Support counting terminates early whenever the sum of the
     * current support count and the number of unprocessed
     * transactions falls below the minimum support count.
     * This optimization cannot eliminate a frequent candidate.
     *
     * @param database            the transaction database.
     * @param candidates          the candidate itemsets to evaluate.
     * @param supportCountMap     the map in which the exact support
     *                            counts of frequent candidates
     *                            are stored.
     * @param minimumSupportCount the minimum absolute support count.
     *
     * @return the candidate itemsets occurring in the database and
     *         satisfying the minimum support count.
     */
    private ItemSetList<I>
        countSupport(ItemSetList<I>           database,
                     ItemSetList<I>           candidates,
                     Map<ItemSet<I>, Integer> supportCountMap,
                     int                      minimumSupportCount) {

        ItemSetList<I> result = new ItemSetList<>();

        for (ItemSet<I> candidate : candidates) {
            int supportCount  = 0;
            int candidateSize = candidate.size();
            int remaining     = database.size();

            for (ItemSet<I> transaction : database) {
                --remaining;

                // A transaction containing fewer items than the
                // candidate cannot contain the entire candidate.
                // Avoid the potentially expensive containment test
                // in that case.
                if (transaction.size() >= candidateSize
                        && transaction.containsAll(candidate)) {

                    ++supportCount;
                }

                // EARLY TERMINATION:
                //
                // Even if every remaining transaction contains
                // the candidate, its final support count cannot
                // exceed supportCount + remaining.
                //
                // Reject the candidate immediately if this upper
                // bound is below the minimum support count.
                if (supportCount + remaining < minimumSupportCount) {
                    break;
                }
            }

            // Retain only candidates occurring at least once
            // and satisfying the minimum support count.
            //
            // The positive support requirement also excludes
            // nonexistent itemsets when the threshold is zero.
            if (supportCount > 0 && supportCount >= minimumSupportCount) {

                result.addItemSet  (candidate);
                supportCountMap.put(candidate, supportCount);
            }
        }

        return result;
    }
}
