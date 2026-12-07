
package io.github.coderodde.data.mining.frequentitemsets;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Implements the Eclat (Equivalence Class Transformation) algorithm
 * for mining frequent itemsets from a transaction database.
 * <p>
 * Unlike Apriori, which operates on a horizontal representation of
 * the transaction database, Eclat employs a vertical representation.
 * Each itemset is associated with a transaction identifier set
 * (TID set) containing the identifiers of all transactions in which
 * the itemset occurs.
 * <p>
 * The support count of an itemset is the cardinality of its TID set.
 * The TID set of the union of two itemsets is obtained by intersecting
 * their respective TID sets.
 * <p>
 * This implementation represents TID sets using {@link BitSet},
 * allowing intersections to be computed efficiently using bitwise
 * operations.
 * <p>
 * The algorithm traverses the itemset search space in a depth-first
 * manner. At each recursive invocation, a common prefix is extended
 * with frequent suffix items. Extensions failing to satisfy the
 * minimum support threshold are discarded according to the
 * downward-closure property of support.
 * <p>
 * Initially, singleton itemsets are ordered by ascending support
 * count, with ties broken by the natural ordering of their items.
 * This heuristic may reduce the size of intermediate search spaces
 * by processing less frequent items first.
 *
 * @param <I> the item type.
 */
public final class EclatFrequentItemsetMiner<I extends Comparable<? super I>>
             implements FrequentItemsetMiner<I> {

    /**
     * Represents a frequent extension of an implicit common prefix
     * in the Eclat search tree.
     * <p>
     * Each node stores an extension item, the TID set of the itemset
     * obtained by appending that item to the current prefix, and the
     * corresponding absolute support count.
     *
     * @param <I> the item type.
     */
    private static final class Node<I> {

        /**
         * The item extending the current common prefix.
         */
        I item;

        /**
         * The transaction identifier set of the itemset represented
         * by this node.
         * <p>
         * Bit {@code i} is set if and only if transaction {@code i}
         * contains every item in the represented itemset.
         */
        BitSet tidSet;

        /**
         * The absolute support count of the represented itemset.
         * Equal to the cardinality of {@link #tidSet}.
         */
        int supportCount;

        /**
         * Constructs a node representing a frequent itemset extension.
         *
         * @param item         the extension item.
         * @param tidSet       the transaction identifier set.
         * @param supportCount the cardinality of the transaction
         *                     identifier set.
         */
        Node(I item, BitSet tidSet, int supportCount) {
            this.item         = item;
            this.tidSet       = tidSet;
            this.supportCount = supportCount;
        }
    }

    /**
     * Mines all nonempty frequent itemsets occurring in the input
     * transaction database and satisfying the specified minimum
     * support threshold.
     * <p>
     * The horizontal transaction database is first transformed into
     * a vertical representation consisting of frequent singleton
     * itemsets and their respective TID sets. The remaining frequent
     * itemsets are subsequently discovered through recursive TID set
     * intersections.
     *
     * @param database       the transaction database.
     * @param minimumSupport the minimum relative support threshold.
     *
     * @return the discovered frequent itemsets, their absolute
     *         support counts, the minimum support threshold, and
     *         the number of transactions in the database.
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

        // Convert the relative minimum support threshold into an
        // absolute support count. Subsequent frequency tests can
        // therefore use integer comparisons instead of divisions.
        int minimumSupportCount = (int) Math.ceil(minimumSupport.value() *
                                                  transactionCount);

        // Floating-point multiplication may round a mathematically
        // integral result slightly upward, causing Math.ceil() to
        // produce an excessively large minimum support count.
        //
        // Check whether the preceding integer already satisfies
        // the original relative support threshold.
        if (minimumSupportCount > 0
                && (double) (minimumSupportCount - 1) /
                             transactionCount >= minimumSupport.value()) {

            minimumSupportCount--;
        }

        // Restrict the search to itemsets occurring in at least
        // one transaction, even if the minimum support is zero.
        minimumSupportCount = Math.max(1, minimumSupportCount);

        // Transform the horizontal transaction database into its
        // vertical representation and discard infrequent items.
        List<Node<I>> nodes = createInitialNodes(database,
                                                 minimumSupportCount);

        // Accumulate all discovered frequent itemsets and their
        // exact absolute support counts.
        ItemSetList<I> result                    = new ItemSetList<>();
        Map<ItemSet<I>, Integer> supportCountMap = new HashMap<>();

        // Start the depth-first traversal with an empty common
        // prefix and all frequent singleton itemsets as extensions.
        mineImpl(new ArrayList<>(),
                 nodes,
                 minimumSupportCount,
                 result,
                 supportCountMap);

        return new FrequentItemSetData<>(result,
                                         supportCountMap,
                                         minimumSupport,
                                         transactionCount);
    }

    /**
     * Constructs the initial collection of frequent singleton
     * itemset nodes.
     * <p>
     * Each transaction is assigned a unique, zero-based transaction
     * identifier. For every distinct item, a bit set is constructed
     * containing the identifiers of all transactions in which that
     * item occurs.
     * <p>
     * Items whose TID set cardinalities fall below the minimum
     * support count are discarded.
     * <p>
     * The remaining nodes are sorted by ascending support count,
     * with ties broken by the natural ordering of the items.
     *
     * @param database            the transaction database.
     * @param minimumSupportCount the minimum absolute support count.
     *
     * @return the sorted collection of frequent singleton itemset
     *         nodes.
     */
    private List<Node<I>> createInitialNodes(ItemSetList<I> database,
                                             int minimumSupportCount) {

        // VERTICAL DATABASE REPRESENTATION:
        //
        // Map each distinct item to the set of transaction
        // identifiers in which that item occurs.
        Map<I, BitSet> tidSetMap = new HashMap<>();

        int transactionId = 0;

        // Scan the horizontal transaction database exactly once.
        //
        // For each item occurring in the current transaction,
        // set the corresponding transaction identifier bit.
        for (ItemSet<I> transaction : database) {
            for (I item : transaction) {
                tidSetMap.computeIfAbsent(
                        item,
                        key -> new BitSet())
                    .set(transactionId);
            }

            // Assign a unique identifier to the next transaction.
            ++transactionId;
        }

        List<Node<I>> nodes = new ArrayList<>(tidSetMap.size());

        // FREQUENT SINGLETON GENERATION:
        //
        // The support count of an item is precisely the number
        // of set bits in its TID set.
        for (Map.Entry<I, BitSet> entry : tidSetMap.entrySet()) {

            BitSet tidSet    = entry.getValue();
            int supportCount = tidSet.cardinality();

            // By the downward-closure property of support, no
            // frequent itemset can contain an infrequent item.
            // Consequently, infrequent singleton itemsets can
            // be discarded permanently.
            if (supportCount >= minimumSupportCount) {
                nodes.add(new Node<>(entry.getKey(),
                                     tidSet,
                                     supportCount));
            }
        }

        // ITEM ORDERING HEURISTIC:
        //
        // Process less frequent items first. Since their TID sets
        // contain fewer transaction identifiers, their intersections
        // may fall below the minimum support threshold more often,
        // reducing the size of the recursive search space.
        //
        // Break support count ties using the natural item ordering.
        nodes.sort((a, b) -> {
            int cmp = Integer.compare(a.supportCount, b.supportCount);

            return cmp != 0 ? cmp : a.item.compareTo(b.item);
        });

        return nodes;
    }

    /**
     * Recursively mines frequent itemsets sharing a common prefix.
     * <p>
     * Let {@code P} denote the current common prefix. Each node
     * represents a frequent itemset of the form
     * {@code P} &cup; {@code {x}}, where {@code x} is the extension
     * item stored in that node.
     * <p>
     * For each extension item {@code x}, the algorithm emits the
     * corresponding frequent itemset and constructs a new collection
     * of suffix nodes by intersecting its TID set with the TID sets
     * of all subsequent nodes.
     * <p>
     * The intersection of the TID sets of two itemsets is precisely
     * the TID set of their union. Consequently, the support count
     * of the union can be obtained without rescanning the original
     * transaction database.
     * <p>
     * Intersections whose cardinalities fall below the minimum
     * support count are discarded. The remaining intersections
     * constitute the search space of the next recursive invocation.
     * <p>
     * Restricting extensions to subsequent nodes ensures that each
     * frequent itemset is generated exactly once.
     * <p>
     * The prefix list is shared among recursive invocations and
     * restored through backtracking, avoiding the allocation of
     * a separate prefix list for every recursive invocation.
     *
     * @param prefix              the current common itemset prefix.
     * @param nodes               the frequent extensions of the
     *                            current prefix.
     * @param minimumSupportCount the minimum absolute support count.
     * @param result              the collection accumulating all
     *                            discovered frequent itemsets.
     * @param supportCountMap     the map accumulating the exact
     *                            support counts of the discovered
     *                            frequent itemsets.
     */
    private void mineImpl(List<I>                  prefix,
                          List<Node<I>>            nodes,
                          int                      minimumSupportCount,
                          ItemSetList<I>           result,
                          Map<ItemSet<I>, Integer> supportCountMap) {

        int size = nodes.size();

        // Explore each frequent extension of the current prefix
        // in depth-first order.
        for (int i = 0; i < size; ++i) {

            Node<I> currentNode = nodes.get(i);

            // Extend the common prefix P with the current item x,
            // obtaining the frequent itemset P union {x}.
            prefix.add(currentNode.item);

            // MATERIALIZE THE FREQUENT ITEMSET:
            //
            // Copy the current prefix into an independent itemset.
            // This is necessary because the prefix list is mutable
            // and will be modified by subsequent recursive calls.
            ItemSet<I> itemSet = new ItemSet<>();

            for (I item : prefix) {
                itemSet.add(item);
            }

            // The current node already stores the exact support
            // count of the extended prefix. No additional support
            // counting is necessary.
            result.addItemSet(itemSet);
            supportCountMap.put(itemSet,
                                currentNode.supportCount);

            // Construct the equivalence class of frequent
            // extensions sharing the newly extended prefix.
            //
            // At most size - i - 1 subsequent nodes can contribute
            // an extension to this equivalence class.
            List<Node<I>> suffixNodes = new ArrayList<>(size - i - 1);

            // ECLAT JOIN STEP:
            //
            // Consider only nodes following the current node.
            // This imposes a consistent extension order and
            // prevents duplicate itemset generation.
            for (int j = i + 1; j < size; ++j) {
                Node<I> nextNode = nodes.get(j);

                // Let P denote the common prefix before appending
                // the current item x, and let y denote the item
                // stored in nextNode.
                //
                // currentNode.tidSet = TID(P union {x})
                // nextNode.tidSet    = TID(P union {y})
                //
                // Their intersection is:
                //
                // TID(P union {x, y})
                //
                // Clone the current TID set because BitSet.and()
                // modifies its receiver. The original TID sets
                // must remain intact for subsequent intersections.
                BitSet intersection = (BitSet) currentNode.tidSet.clone();

                // Compute the intersection using bitwise AND.
                intersection.and(nextNode.tidSet);

                // The number of set bits in the intersection is
                // the exact support count of the extended itemset.
                int supportCount = intersection.cardinality();

                // ECLAT PRUNING STEP:
                //
                // Support is antimonotonic under itemset inclusion:
                // adding items to an itemset cannot increase its
                // support count.
                //
                // Therefore, if the intersection is infrequent,
                // every further extension of the corresponding
                // itemset is also infrequent.
                if (supportCount >= minimumSupportCount) {
                    suffixNodes.add(new Node<>(nextNode.item,
                                               intersection,
                                               supportCount));
                }
            }

            // DEPTH-FIRST RECURSION:
            //
            // Recursively enumerate all frequent supersets of the
            // extended prefix using the newly constructed vertical
            // database representation.
            //
            // If no frequent extensions remain, the current
            // search branch is complete.
            if (!suffixNodes.isEmpty()) {
                mineImpl(prefix,
                         suffixNodes,
                         minimumSupportCount,
                         result,
                         supportCountMap);
            }

            // BACKTRACKING:
            //
            // Restore the common prefix to its original state
            // before exploring the next sibling in the search tree.
            prefix.removeLast();
        }
    }
}
