package io.github.coderodde.data.mining.frequentitemsets;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 *
 * @param <I> the item type.
 */
public final class AprioriFrequentItemsetMiner<I extends Comparable<? super I>> 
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
            throw new IllegalArgumentException("The input database is empty.");
        }
        
        int transactionCount    = database.size();
        int minimumSupportCount = (int) Math.ceil(minimumSupport.value() *
                                                  transactionCount);
        
        if (minimumSupportCount > 0 && (double) (minimumSupportCount - 1) 
                                       / transactionCount >= minimumSupport.value()) {
            minimumSupportCount--;
        }
        
        Map<ItemSet<I>, Integer> supportCountMap = new HashMap<>();
        
        ItemSetList<I> current = findFrequentItems(database,
                                                   supportCountMap,
                                                   minimumSupportCount);
        
        ItemSetList<I> result = new ItemSetList<>();
        
        while (!current.isEmpty()) {
            result.addItemSetList(current);
            
            ItemSetList<I> candidates = generateCandidates(current);
            
            if (candidates.isEmpty()) {
                break;
            }
            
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
    
    private ItemSetList<I> 
        findFrequentItems(ItemSetList<I> database,
                          Map<ItemSet<I>, Integer> supportCountMap,
                          int minimumSupportCount) {
        
        Map<I, Integer> counts = new HashMap<>();
        
        for (ItemSet<I> transaction : database) {
            for (I item : transaction) {
                counts.merge(item, 1, Integer::sum);
            }
        }
        
        ItemSetList<I> result = new ItemSetList<>();
        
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
        
    private ItemSetList<I> generateCandidates(ItemSetList<I> itemsetList) {
        
        List<List<I>> lists    = new ArrayList<>(itemsetList.size());
        Set<ItemSet<I>> lookup = new HashSet<>();
        
        for (ItemSet<I> itemset : itemsetList) {
            List<I> list = new ArrayList<>(itemset.size());
            
            itemset.forEach(list::add);
            list.sort(null);
            
            lists.add(list);
            lookup.add(itemset);
        }
        
        lists.sort(this::compareLists);
        
        ItemSetList<I> result = new ItemSetList<>();
        
        int size = lists.size();
        
        for (int i = 0; i < size; ++i) {
            List<I> first = lists.get(i);
            
            for (int j = i + 1; j < size; ++j) {
                List<I> second = lists.get(j);
                
                if (!haveSamePrefix(first, second)) {
                    break;
                }
                
                List<I> merged = new ArrayList<>(first.size() + 1);
                
                merged.addAll(first);
                merged.add(second.getLast());
                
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
    
    private boolean allSubsetsFrequent(List<I> candidate,
                                       Set<ItemSet<I>> lookup) {
        int size = candidate.size();
        
        for (int omitted = 0; omitted < size - 2; ++omitted) {
            ItemSet<I> subset = new ItemSet<>(size - 1);
            
            for (int i = 0; i < size; ++i) {
                if (i != omitted) {
                    subset.add(candidate.get(i));
                }
            }
            
            if (!lookup.contains(subset)) {
                return false;
            }
        }
        
        return true;
    }
    
    private int compareLists(List<I> first,
                             List<I> second) {
        
        int length = Math.min(first.size(), second.size());
        
        for (int i = 0; i < length; ++i) {
            int cmp = first.get(i).compareTo(second.get(i));
            
            if (cmp != 0) {
                return cmp;
            }
        }
        
        return Integer.compare(first.size(), second.size());
    }
    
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
                
                if (transaction.size() >= candidateSize
                        && transaction.containsAll(candidate)) {
                    
                    ++supportCount;
                }
                
                if (supportCount + remaining < minimumSupportCount) {
                    break;
                }
            }
            
            if (supportCount > 0 && supportCount >= minimumSupportCount) {
                
                result.addItemSet  (candidate);
                supportCountMap.put(candidate, supportCount);
            }
        }
        
        return result;
    }
}
