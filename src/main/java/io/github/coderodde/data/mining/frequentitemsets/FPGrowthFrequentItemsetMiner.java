package io.github.coderodde.data.mining.frequentitemsets;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Implements the FP-growth algorithm for mining nonempty frequent itemsets.
 * <p>
 * Transactions are encoded as integer item identifiers and compressed into a
 * frequent-pattern tree (FP-tree). Frequent patterns are discovered recursively
 * by constructing conditional pattern bases and conditional FP-trees, without
 * explicitly generating candidate itemsets as in Apriori.
 * <p>
 * If a tree consists of a single path, all nonempty combinations of its nodes
 * are enumerated directly. Their support counts are the minimum counts of the
 * selected nodes.
 *
 * @param <I> the item type.
 */
public final class FPGrowthFrequentItemsetMiner<I extends Comparable<? super I>> 
                implements FrequentItemsetMiner<I> {

    /**
     * The sentinel identifier reserved for the FP-tree root.
     */
    private static final int ROOT_ITEM = -1;
    
    /**
     * Represents a node in an FP-tree.
     */
    private static final class Node {
        
        /**
         * The encoded item identifier.
         */
        int                item;
        /**
         * The parent node, or {@code null} for the root.
         */
        Node               parent;
        /**
         * The next node representing the same item in the header chain.
         */
        Node               next;
        /**
         * The lazily allocated map from item identifiers to child nodes.
         */
        Map<Integer, Node> children;
        /**
         * The total weight of paths passing through this node.
         */
        int                count;
        
        /**
         * Constructs an FP-tree node.
         *
         * @param item   the encoded item identifier.
         * @param count  the initial path weight.
         * @param parent the parent node.
         */
        Node(int item, int count, Node parent) {
            this.item   = item;
            this.count  = count;
            this.parent = parent;
        }
        
        /**
         * Returns the child representing the specified item.
         *
         * @param item the encoded item identifier.
         * 
         * @return the child node, or {@code null} if absent.
         */
        Node getChild(int item) {
            return children == null ? null : children.get(item);
        }
        
        /**
         * Adds a child to this node, allocating the child map if necessary.
         *
         * @param child the child node to add.
         */
        void addChild(Node child) {
            if (children == null) {
                children = new HashMap<>();
            }
            
            children.put(child.item, child);
        }
    }
    
    /**
     * Stores the support count and node-link chain for an item.
     */
    private static final class Header {
        /**
         * The encoded item identifier.
         */
        int  item;
        /**
         * The absolute support count of this item in the current tree.
         */
        int  supportCount;
        /**
         * The first node in the node-link chain.
         */
        Node first;
        /**
         * The last node in the node-link chain.
         */
        Node last;
        
        /**
         * Constructs a header table entry.
         *
         * @param item the encoded item identifier.
         * @param supportCount the absolute support count.
         */
        Header(int item, int supportCount) {
            this.item         = item;
            this.supportCount = supportCount;
        }
        
        /**
         * Appends a node to the node-link chain in constant time.
         *
         * @param node the node to append.
         */
        void append(Node node) {
            if (first == null) {
                first = node;
            } else {
                last.next = node;
            }
            
            last = node;
        }
    }
    
    /**
     * Represents a transaction or conditional prefix path with a multiplicity.
     *
     * @param items the encoded items in the path.
     * @param count the weight of the path.
     */
    private static final record WeightedPath(int[] items, int count) {}
    
    /**
     * Represents an FP-tree together with its header table and mining order.
     */
    private static final class FPTree {
        /**
         * The sentinel root of the tree.
         */
        Node root                      = new Node(ROOT_ITEM, 0, null);
        /**
         * Maps encoded items to their header table entries.
         */
        Map<Integer, Header> headerMap = new HashMap<>();
        /**
         * The headers in reverse insertion order, from least to most frequent.
         */
        List<Header> miningOrder       = new ArrayList<>();
        
        /**
         * Inserts a weighted, filtered, rank-ordered path into the tree.
         *
         * @param items  the encoded items.
         * @param length the number of valid array elements.
         * @param count  the path weight.
         */
        void insert(int[] items, int length, int count) {
            // Start at the sentinel root and reuse existing shared prefixes.
            Node current = root;
            
            for (int i = 0; i < length; ++i) {
                int item   = items[i];
                Node child = current.getChild(item);
                
                // Create a new branch only when the prefix cannot be extended in place.
                if (child == null) {
                    child = new Node(item, count, current);
                    current.addChild(child);
                    headerMap.get(item).append(child);
                } else {
                    // Merge the weight into the existing shared prefix.
                    child.count += count;
                }
                
                current = child;
            }
        }
        
        /**
         * Tests whether this tree has any frequent items.
         *
         * @return {@code true} if the header mining order is empty.
         */
        boolean isEmpty() {
            return miningOrder.isEmpty();
        }
    }
    
    /**
     * Mines the nonempty frequent itemsets occurring in the database.
     *
     * @param database       the transaction database.
     * @param minimumSupport the minimum relative support threshold.
     * 
     * @return the frequent itemsets and their support information.
     * 
     * @throws NullPointerException     if either argument is {@code null}.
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
        int minimumCount = computeMinimumCount(transactionCount,
                                               minimumSupport.value());
        
        // Encode arbitrary items as compact integer identifiers.
        Map<I, Integer> itemIdMap = new HashMap<>();
        List<I> itemList          = new ArrayList<>();
        List<WeightedPath> paths  = new ArrayList<>(transactionCount);
        
        for (ItemSet<I> transaction : database) {
            int[] items = new int[transaction.size()];
            int index   = 0;
            
            for (I item : transaction) {
                int id = itemIdMap.computeIfAbsent(item, key -> {
                    int newId = itemList.size();
                    itemList.add(key);
                    return newId;
                });
                
                items[index++] = id;
            }
            
            // Each original transaction contributes a unit weight.
            paths.add(new WeightedPath(items, 1));
        }
        
        ItemSetList<I> result                    = new ItemSetList<>();
        Map<ItemSet<I>, Integer> supportCountMap = new HashMap<>();
        FPTree tree                              = buildTree(paths, 
                                                             minimumCount);
        
        // Reuse one buffer across recursive calls; only its active prefix is 
        // valid.
        int[] pattern = new int[itemList.size()];
        
        mineTree(tree,
                 pattern,
                 0,
                 minimumCount,
                 itemList,
                 result,
                 supportCountMap);
        
        return new FrequentItemSetData<>(result,
                                         supportCountMap,
                                         minimumSupport,
                                         transactionCount);
    }
    
    /**
     * Builds an FP-tree from weighted paths, discarding infrequent items and
     * ordering the remaining items by decreasing weighted support.
     *
     * @param paths        the weighted input paths.
     * @param minimumCount the minimum absolute support count.
     * 
     * @return the constructed FP-tree.
     */
    private static FPTree buildTree(List<WeightedPath> paths,
                                    int minimumCount) {
        
        // Count weighted item occurrences in the current conditional database.
        Map<Integer, Integer> frequencyMap = new HashMap<>();
        
        for (WeightedPath path : paths) {
            for (int item : path.items()) {
                frequencyMap.merge(item, path.count(), Integer::sum);
            }
        }
        
        // Discard infrequent items using the downward-closure property of 
        // support.
        frequencyMap.entrySet()
                    .removeIf(entry -> entry.getValue() < minimumCount);
        
        FPTree tree = new FPTree();
        
        if (frequencyMap.isEmpty()) {
            return tree;
        }
        
        List<Integer> orderedItems = new ArrayList<>(frequencyMap.keySet());
        
        // Order frequent items by decreasing support, breaking ties by 
        // identifier.
        orderedItems.sort(
                Comparator.<Integer>comparingInt(frequencyMap::get)
                          .reversed()
                          .thenComparingInt(Integer::intValue));
        
        // Assign ranks and initialize the header table before inserting paths.
        Map<Integer, Integer> rankMap = new HashMap<>();
        
        for (int rank = 0; 
                 rank < orderedItems.size();
                 rank++) {
            
            int item = orderedItems.get(rank);
            
            rankMap.put(item, rank);
            
            Header header = new Header(item,
                                       frequencyMap.get(item));
            
            tree.headerMap.put(item, header);
        }
        
        // Mine in reverse rank order to enumerate patterns without duplication.
        for (int i = orderedItems.size() - 1;
                 i >= 0; 
                 i--) {
            
            tree.miningOrder.add(tree.headerMap.get(orderedItems.get(i)));
        }
        
        for (WeightedPath path : paths) {
            // Remove infrequent items before ordering and compressing this path.
            int[] filteredItems = new int[path.items().length];
            
            int length = 0;
            
            for (int item : path.items()) {
                if (rankMap.containsKey(item)) {
                    filteredItems[length++] = item;
                }
            }
            
            // Use the same rank order for every path to maximize shared prefixes.
            sortByRank(filteredItems,
                       length, 
                       rankMap);
            
            tree.insert(filteredItems, 
                        length, 
                        path.count());
        }
        
        return tree;
    }
    
    /**
     * Sorts the valid prefix of an item array by ascending rank using insertion
     * sort.
     *
     * @param items   the encoded items to sort in place.
     * @param length  the number of valid array elements.
     * @param rankMap the mapping from item identifiers to ranks.
     */
    private static void sortByRank(int[]                 items,
                                   int                   length,
                                   Map<Integer, Integer> rankMap) {
        // Insertion sort avoids boxing the primitive item identifiers.
        for (int i = 1; i < length; ++i) {
            int item = items[i];
            int rank = rankMap.get(item);
            int j = i - 1;
            
            while (j >= 0 && rankMap.get(items[j]) > rank) {
                items[j + 1] = items[j];
                --j;
            }
            
            items[j + 1] = item;
        }
    }
    
    /**
     * Recursively mines an FP-tree by extending the current suffix pattern.
     *
     * @param tree            the current FP-tree.
     * @param pattern         the reusable pattern buffer.
     * @param patternLength   the number of items in the current suffix.
     * @param minimumCount    the minimum absolute support count.
     * @param itemList        the mapping from identifiers to original items.
     * @param result          the accumulator for frequent itemsets.
     * @param supportCountMap the accumulator for absolute support counts.
     */
    private void mineTree(FPTree                   tree,
                          int[]                    pattern,
                          int                      patternLength,
                          int                      minimumCount,
                          List<I>                  itemList,
                          ItemSetList<I>           result,
                          Map<ItemSet<I>, Integer> supportCountMap) {
        
        if (tree.isEmpty()) {
            return;
        }
        
        // A single path can be mined directly without building conditional
        // trees.
        List<Node> singlePath = getSinglePath(tree);
        
        if (singlePath != null) {
            enumerateSinglePath(singlePath,
                                0,
                                pattern,
                                patternLength,
                                Integer.MAX_VALUE,
                                itemList,
                                result,
                                supportCountMap);
            return;
        }
        
        // Extend the suffix by one item, processing headers in reverse rank 
        // order.
        for (Header header : tree.miningOrder) {
            pattern[patternLength] = header.item;
            
            emitPattern(pattern,
                        patternLength + 1,
                        header.supportCount,
                        itemList,
                        result,
                        supportCountMap);
            
            // Project the database onto the newly extended suffix.
            List<WeightedPath> conditionalPatternBase = 
                    getConditionalPatternBase(header);
            
            // Recount and prune items within the projected database.
            FPTree conditionalTree = 
                    buildTree(conditionalPatternBase,
                              minimumCount);
            
            // Recurse using the extended suffix; deeper buffer entries may be 
            // overwritten.
            mineTree(conditionalTree,
                     pattern,
                     patternLength + 1,
                     minimumCount,
                     itemList,
                     result,
                     supportCountMap);
        }
    }
    
    /**
     * Extracts the conditional pattern base of the item represented by a 
     * header.
     *
     * @param header the header whose node-link chain is traversed.
     * 
     * @return the weighted nonempty prefix paths preceding the item.
     */
    private static List<WeightedPath> 
            getConditionalPatternBase(Header header) {
                
        List<WeightedPath> paths = new ArrayList<>();
        
        // Visit every occurrence of the suffix item through its node-link
        // chain.
        for (Node node = header.first;
                  node != null;
                  node = node.next) {
                
            // Count the ancestors, excluding the sentinel root.
            int length = 0;
            
            for (Node parent = node.parent;
                      parent.item != ROOT_ITEM;
                      parent = parent.parent) {
                
                ++length;
            }
            
            // An empty prefix cannot extend the current suffix.
            if (length == 0) {
                continue;
            }
            
            int[] items = new int[length];
            // Walk upward but fill backward to preserve root-to-leaf order.
            int index   = length;
            
            for (Node parent = node.parent;
                      parent.item != ROOT_ITEM;
                      parent = parent.parent) {
                
                items[--index] = parent.item;
            }
            
            // Use the suffix node count, not the ancestor counts, as the path 
            // weight.
            paths.add(new WeightedPath(items, node.count));
        }
        
        return paths;
    }
            
    /**
     * Determines whether an FP-tree consists of a single unbranched path.
     *
     * @param tree the FP-tree to inspect.
     * 
     * @return the nodes in root-to-leaf order, excluding the root, or
     *         {@code null} if the tree branches.
     */
    private static List<Node> getSinglePath(FPTree tree) {
        List<Node> path = new ArrayList<>();
        
        Node current = tree.root;
        
        while (current.children != null && 
              !current.children.isEmpty()) {
            
            // A branching node rules out the single-path optimization.
            if (current.children.size() != 1) {
                return null;
            }
            
            current = current.children.values().iterator().next();
            
            path.add(current);
        }
        
        return path;
    }
    
    /**
     * Enumerates all nonempty extensions of the current pattern using nodes
     * from a single FP-tree path.
     *
     * @param path            the unbranched tree path.
     * @param fromIndex       the first eligible node index.
     * @param pattern         the reusable pattern buffer.
     * @param patternLength   the current pattern length.
     * @param currentSupport  the minimum count among selected path nodes.
     * @param itemList        the mapping from identifiers to original items.
     * @param result          the accumulator for frequent itemsets.
     * @param supportCountMap the accumulator for absolute support counts.
     */
    private void enumerateSinglePath(List<Node>               path,
                                     int                      fromIndex,
                                     int[]                    pattern,
                                     int                      patternLength,
                                     int                      currentSupport,
                                     List<I>                  itemList,
                                     ItemSetList<I>           result,
                                     Map<ItemSet<I>, Integer> supportCountMap) {
        
        for (int i = fromIndex; i < path.size(); ++i) {
            Node node        = path.get(i);
            // The support of a path combination equals its smallest selected 
            // node count.
            int supportCount = Math.min(currentSupport, node.count);
            
            pattern[patternLength] = node.item;
            
            emitPattern(pattern,
                        patternLength + 1,
                        supportCount,
                        itemList,
                        result,
                        supportCountMap);
            
            // Only consider later nodes to enumerate each combination exactly 
            // once.
            enumerateSinglePath(path,
                                i + 1,
                                pattern,
                                patternLength + 1,
                                supportCount,
                                itemList,
                                result,
                                supportCountMap);
        }
    }
    
    /**
     * Decodes and stores a discovered frequent pattern and its support count.
     *
     * @param pattern         the encoded pattern buffer.
     * @param patternLength   the number of valid pattern elements.
     * @param supportCount    the absolute support count.
     * @param itemList        the mapping from identifiers to original items.
     * @param result          the accumulator for frequent itemsets.
     * @param supportCountMap the accumulator for absolute support counts.
     */
    private void emitPattern(int[]                    pattern,
                             int                      patternLength,
                             int                      supportCount,
                             List<I>                  itemList,
                             ItemSetList<I>           result,
                             Map<ItemSet<I>, Integer> supportCountMap) {
        
        // Decode the active buffer prefix into a new independent itemset.
        ItemSet<I> itemset = new ItemSet<>(patternLength);
        
        for (int i = 0; i < patternLength; ++i) {
            itemset.add(itemList.get(pattern[i]));
        }
        
        result.addItemSet(itemset);
        supportCountMap.put(itemset, supportCount);
    }
    
    /**
     * Finds the smallest positive support count satisfying the relative support
     * threshold using binary search over the interval from one to the 
     * transaction count, assuming a valid threshold in the interval [0, 1].
     *
     * @param transactionCount the positive number of transactions.
     * @param minimumSupport   the minimum relative support threshold.
     * 
     * @return the minimum positive absolute support count.
     */
    private static int computeMinimumCount(int transactionCount,
                                           double minimumSupport) {
        // Exclude zero-support itemsets even when the relative threshold is zero.
        int low  = 1;
        int high = transactionCount;
        
        while (low < high) {
            // Use an overflow-safe midpoint for the monotone support predicate.
            int middle = low + (high - low) / 2;
            
            if ((double) middle / transactionCount >= minimumSupport) {
                // The midpoint satisfies the threshold; search for a smaller valid count.
                high = middle;
            } else {
                // The midpoint is insufficient; discard it and all smaller counts.
                low = middle + 1;
            }
        }
        
        return low;
    }
}
