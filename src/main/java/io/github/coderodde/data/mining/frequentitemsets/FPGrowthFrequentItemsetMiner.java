package io.github.coderodde.data.mining.frequentitemsets;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 *
 * @param <I> 
 */
public final class FPGrowthFrequentItemsetMiner<I extends Comparable<? super I>> 
                implements FrequentItemsetMiner<I> {

    private static final int ROOT_ITEM = -1;
    
    private static final class Node {
        
        int                item;
        Node               parent;
        Node               next;
        Map<Integer, Node> children;
        int                count;
        
        Node(int item, int count, Node parent) {
            this.item   = item;
            this.count  = count;
            this.parent = parent;
        }
        
        Node getChild(int item) {
            return children == null ? null : children.get(item);
        }
        
        void addChild(Node child) {
            if (children == null) {
                children = new HashMap<>();
            }
            
            children.put(child.item, child);
        }
    }
    
    private static final class Header {
        int  item;
        int  supportCount;
        Node first;
        Node last;
        
        Header(int item, int supportCount) {
            this.item         = item;
            this.supportCount = supportCount;
        }
        
        void append(Node node) {
            if (first == null) {
                first = node;
            } else {
                last.next = node;
            }
            
            last = node;
        }
    }
    
    private static final record WeightedPath(int[] items, int count) {}
    
    private static final class FPTree {
        Node root                      = new Node(ROOT_ITEM, 0, null);
        Map<Integer, Header> headerMap = new HashMap<>();
        List<Header> miningOrder       = new ArrayList<>();
        
        void insert(int[] items, int length, int count) {
            Node current = root;
            
            for (int i = 0; i < length; ++i) {
                int item   = items[i];
                Node child = current.getChild(item);
                
                if (child == null) {
                    child = new Node(item, count, current);
                    current.addChild(child);
                    headerMap.get(item).append(child);
                } else {
                    child.count += count;
                }
                
                current = child;
            }
        }
        
        boolean isEmpty() {
            return miningOrder.isEmpty();
        }
    }
    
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
            
            paths.add(new WeightedPath(items, 1));
        }
        
        ItemSetList<I> result                    = new ItemSetList<>();
        Map<ItemSet<I>, Integer> supportCountMap = new HashMap<>();
        FPTree tree                              = buildTree(paths, 
                                                             minimumCount);
        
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
    
    private static FPTree buildTree(List<WeightedPath> paths,
                                    int minimumCount) {
        
        Map<Integer, Integer> frequencyMap = new HashMap<>();
        
        for (WeightedPath path : paths) {
            for (int item : path.items()) {
                frequencyMap.merge(item, path.count(), Integer::sum);
            }
        }
        
        frequencyMap.entrySet()
                    .removeIf(entry -> entry.getValue() < minimumCount);
        
        FPTree tree = new FPTree();
        
        if (frequencyMap.isEmpty()) {
            return tree;
        }
        
        List<Integer> orderedItems = new ArrayList<>(frequencyMap.keySet());
        
        orderedItems.sort(
                Comparator.<Integer>comparingInt(frequencyMap::get)
                          .reversed()
                          .thenComparingInt(Integer::intValue));
        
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
        
        for (int i = orderedItems.size() - 1;
                 i >= 0; 
                 i--) {
            
            tree.miningOrder.add(tree.headerMap.get(orderedItems.get(i)));
        }
        
        for (WeightedPath path : paths) {
            int[] filteredItems = new int[path.items().length];
            
            int length = 0;
            
            for (int item : path.items()) {
                if (rankMap.containsKey(item)) {
                    filteredItems[length++] = item;
                }
            }
            
            sortByRank(filteredItems,
                       length, 
                       rankMap);
            
            tree.insert(filteredItems, 
                        length, 
                        path.count());
        }
        
        return tree;
    }
    
    private static void sortByRank(int[]                 items,
                                   int                   length,
                                   Map<Integer, Integer> rankMap) {
        // TODO: Arrays.sort?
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
        
        for (Header header : tree.miningOrder) {
            pattern[patternLength] = header.item;
            
            emitPattern(pattern,
                        patternLength + 1,
                        header.supportCount,
                        itemList,
                        result,
                        supportCountMap);
            
            List<WeightedPath> conditionalPatternBase = 
                    getConditionalPatternBase(header);
            
            FPTree conditionalTree = 
                    buildTree(conditionalPatternBase,
                              minimumCount);
            
            mineTree(conditionalTree,
                     pattern,
                     patternLength + 1,
                     minimumCount,
                     itemList,
                     result,
                     supportCountMap);
        }
    }
    
    private static List<WeightedPath> 
            getConditionalPatternBase(Header header) {
                
        List<WeightedPath> paths = new ArrayList<>();
        
        for (Node node = header.first;
                  node != null;
                  node = node.next) {
                
            int length = 0;
            
            for (Node parent = node.parent;
                      parent.item != ROOT_ITEM;
                      parent = parent.parent) {
                
                ++length;
            }
            
            if (length == 0) {
                continue;
            }
            
            int[] items = new int[length];
            int index   = length;
            
            for (Node parent = node.parent;
                      parent.item != ROOT_ITEM;
                      parent = parent.parent) {
                
                items[--index] = parent.item;
            }
            
            paths.add(new WeightedPath(items, node.count));
        }
        
        return paths;
    }
            
    private static List<Node> getSinglePath(FPTree tree) {
        List<Node> path = new ArrayList<>();
        
        Node current = tree.root;
        
        while (current.children != null && 
              !current.children.isEmpty()) {
            
            if (current.children.size() != 1) {
                return null;
            }
            
            current = current.children.values().iterator().next();
            
            path.add(current);
        }
        
        return path;
    }
    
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
            int supportCount = Math.min(currentSupport, node.count);
            
            pattern[patternLength] = node.item;
            
            emitPattern(pattern,
                        patternLength + 1,
                        supportCount,
                        itemList,
                        result,
                        supportCountMap);
            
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
    
    private void emitPattern(int[]                    pattern,
                             int                      patternLength,
                             int                      supportCount,
                             List<I>                  itemList,
                             ItemSetList<I>           result,
                             Map<ItemSet<I>, Integer> supportCountMap) {
        
        ItemSet<I> itemset = new ItemSet<>(patternLength);
        
        for (int i = 0; i < patternLength; ++i) {
            itemset.add(itemList.get(pattern[i]));
        }
        
        result.addItemSet(itemset);
        supportCountMap.put(itemset, supportCount);
    }
    
    private static int computeMinimumCount(int transactionCount,
                                           double minimumSupport) {
        int low  = 1;
        int high = transactionCount;
        
        while (low < high) {
            int middle = low + (high - low) / 2;
            
            if ((double) middle / transactionCount >= minimumSupport) {
                high = middle;
            } else {
                low = middle + 1;
            }
        }
        
        return low;
    }
}
