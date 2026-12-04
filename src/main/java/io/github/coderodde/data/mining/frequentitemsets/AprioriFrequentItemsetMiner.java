package io.github.coderodde.data.mining.frequentitemsets;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 *
 */
public final class AprioriFrequentItemsetMiner<I> 
               implements FrequentItemsetMiner<I> {

    /**
     * {@inheritDoc}
     */
    @Override
    public FrequentItemSetData<I> mine(ItemSetList<I> database,
                                       MinimumSupport minimumSupport) {
        
        Objects.requireNonNull(database);
        Objects.requireNonNull(minimumSupport);
        
        if (database.isEmpty()) {
            return FrequentItemSetData.empty();
        }
        
        // TODO: size?
        Map<ItemSet<I>, Integer> supportCountMap = new HashMap<>();
        ItemSetList<I> frequentItemList = findFrequentItems(database,
                                                            supportCountMap,
                                                            minimumSupport);
        Map<Integer, ItemSetList<I>> map = new HashMap<>();
        map.put(1, frequentItemList);
        
        int k = 1;
        
        do {
            ++k;
            
            ItemSetList<I> candidateList = generateCandidates(map.get(k - 1));
            
            for (ItemSet<I> transaction : database) {
                ItemSetList<I> candidateList2 = subset(candidateList,
                                                       transaction);
                
                for (ItemSet<I> itemset : candidateList2) {
                    supportCountMap.put(
                            itemset, 
                            supportCountMap.getOrDefault(itemset, 0) + 1);
                }
            }
            
            map.put(k, getNextItemsets(candidateList,
                                       supportCountMap,
                                       minimumSupport,
                                       database.size()));
            
        } while (!map.get(k).isEmpty());
        
        return new FrequentItemSetData<>(extractFrequentItemsets(map), supportCountMap, minimumSupport, database.size());
    }

    private ItemSetList<I> 
        findFrequentItems(ItemSetList<I    >       itemsets, 
                          Map<ItemSet<I>, Integer> supportCountMap, 
                          MinimumSupport           minimumSupport) {
            
        Map<I, Integer> map = new HashMap<>();
        
        for (ItemSet<I> itemset : itemsets) {
            for (I item : itemset) {
                ItemSet<I> tmp = new ItemSet<>(item);
                
                // TODO: computeIfAbsent?
                if (supportCountMap.containsKey(tmp)) {
                    supportCountMap.put(tmp, supportCountMap.get(tmp) + 1);
                } else {
                    supportCountMap.put(tmp, 1);
                }
                
                map.put(item, map.getOrDefault(item, 0) + 1);
            }
        }
        
        ItemSetList<I> frequentItemsets = new ItemSetList<>();
        
        for (Map.Entry<I, Integer> entry : map.entrySet()) {
            if (1.0 * entry.getValue() / 
                itemsets.size() >= minimumSupport.value()) {
                
                ItemSet<I> itemset = new ItemSet<>(entry.getKey());
                
                frequentItemsets.addItemSet(itemset);
            }
        }
        
        return frequentItemsets;
    }

    private ItemSetList<I> generateCandidates(ItemSetList<I> itemsetList) {
        List<List<I>> list = new ArrayList<>(itemsetList.size());
        
        for (ItemSet<I> itemset : itemsetList) {
            List<I> l = new ArrayList<>(itemset.size());
            itemset.forEach(l::add);
            Collections.sort(l, ITEM_COMPARATOR);
            list.add(l);
        }
        
        int listSize = list.size();
        
        ItemSetList<I> result = new ItemSetList<>(listSize);
        
        for (int i = 0; i < listSize; ++i) {
            for (int j = i + 1; j < listSize; ++j) {
                ItemSet<I> candidate = tryMergeItemsets(list.get(i), 
                                                        list.get(j));
                
                if (candidate != null) {
                    result.addItemSet(candidate);
                }
            }
        }
        
        return result;
    }
    
    private ItemSet<I> tryMergeItemsets(List<I> itemset1,
                                        List<I> itemset2) {
        
        int length = itemset1.size();
        
        for (int i = 0; i < length - 1; ++i) {
            if (!itemset1.get(i).equals(itemset2.get(i))) {
                return null;
            }
        }
        
        if (itemset1.getLast().equals(itemset2.getLast())) {
            return null;
        }
        
        ItemSet<I> result = new ItemSet<>(length + 1);
        
        for (int i = 0; i < length - 1; ++i) {
            result.add(itemset1.get(i));
        }
        
        result.add(itemset1.getLast());
        result.add(itemset2.getLast());
        return result;
    }
    
    private ItemSetList<I> subset(ItemSetList<I> candidates, 
                                  ItemSet<I>     transaction) {
        
        ItemSetList<I> result = new ItemSetList<>(candidates.size());
        
        for (ItemSet<I> candidate : candidates) {
            if (transaction.containsAll(candidate)) {
                result.addItemSet(candidate);
            }
        }
        
        return result;
    }
    
    private static final Comparator ITEM_COMPARATOR = new Comparator() {
        
        @Override
        public int compare(Object o1, Object o2) {
            return ((Comparable) o1).compareTo(o2);
        }
    };

    private ItemSetList<I> 
        getNextItemsets(ItemSetList<I>           candidates,
                        Map<ItemSet<I>, Integer> supportCountMap,
                        MinimumSupport           minimumSupport,
                        int                      databaseSize) {
            
        ItemSetList<I> result = new ItemSetList<>(candidates.size());
        
        for (ItemSet<I> itemset : candidates) {
            if (supportCountMap.containsKey(itemset)) {
                int supportCount = supportCountMap.get(itemset);
                double support   = (double) supportCount / databaseSize;
                
                if (support >= minimumSupport.value()) {
                    result.addItemSet(itemset);
                }
            }
        }
        
        return result;
    }
        
    private ItemSetList<I> 
        extractFrequentItemsets(Map<Integer, ItemSetList<I>> map) {
            
        ItemSetList<I> result = new ItemSetList<>();
        
        for (ItemSetList<I> itemsetList : map.values()) {
            result.addItemSetList(itemsetList);
        }
        
        return result;
    }
}
