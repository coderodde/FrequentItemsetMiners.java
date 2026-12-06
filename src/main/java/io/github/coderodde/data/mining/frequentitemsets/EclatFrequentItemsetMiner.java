package io.github.coderodde.data.mining.frequentitemsets;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 *
 * @param <I> 
 */
public final class EclatFrequentItemsetMiner<I extends Comparable<? super I>>
             implements FrequentItemsetMiner<I> {

    private static final class Node<I> {
        I      item;
        BitSet tidSet;
        int    supportCount;
        
        Node(I item, BitSet tidSet, int supportCount) {
            this.item         = item;
            this.tidSet       = tidSet;
            this.supportCount = supportCount;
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
        
        int transactionCount    = database.size();
        int minimumSupportCount = (int) Math.ceil(minimumSupport.value() *
                                                  transactionCount);
        
        if (minimumSupportCount > 0
                && (double) (minimumSupportCount - 1) / 
                             transactionCount >= minimumSupport.value()) {
            
            minimumSupportCount--;
        }
        
        minimumSupportCount = Math.max(1, minimumSupportCount);
        List<Node<I>> nodes = createInitialNodes(database,
                                                 minimumSupportCount);
        
        ItemSetList<I> result = new ItemSetList<>();
        Map<ItemSet<I>, Integer> supportCountMap = new HashMap<>();
        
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
    
    private List<Node<I>> createInitialNodes(ItemSetList<I> database,
                                             int minimumSupportCount) {
        
        Map<I, BitSet> tidSetMap = new HashMap<>();
        
        int transactionId = 0;
        
        for (ItemSet<I> transaction : database) {
            for (I item : transaction) {
                tidSetMap.computeIfAbsent(
                        item, 
                        key -> new BitSet())
                    .set(transactionId);
            }
            
            ++transactionId;
        }
        
        List<Node<I>> nodes = new ArrayList<>(tidSetMap.size());
        
        for (Map.Entry<I, BitSet> entry : tidSetMap.entrySet()) {
            
            BitSet tidSet    = entry.getValue();
            int supportCount = tidSet.cardinality();
            
            if (supportCount >= minimumSupportCount) {
                nodes.add(new Node<>(entry.getKey(),
                                     tidSet,
                                     supportCount));
            }
        }
        
        nodes.sort((a, b) -> {
            int cmp = Integer.compare(a.supportCount, b.supportCount);
            
            return cmp != 0 ? cmp : a.item.compareTo(b.item);
        });
        
        return nodes;
    }
    
    private void mineImpl(List<I>                  prefix,
                          List<Node<I>>            nodes,
                          int                      minimumSupportCount,
                          ItemSetList<I>           result,
                          Map<ItemSet<I>, Integer> supportCountMap) {
        
        int size = nodes.size();
        
        for (int i = 0; i < size; ++i) {
            
            Node<I> currentNode = nodes.get(i);
            
            prefix.add(currentNode.item);
            
            ItemSet<I> itemSet = new ItemSet<>();
            
            for (I item : prefix) {
                itemSet.add(item);
            }
            
            result.addItemSet(itemSet);
            supportCountMap.put(itemSet, 
                                currentNode.supportCount);
            
            List<Node<I>> suffixNodes = new ArrayList<>(size - i - 1);
            
            for (int j = i + 1; j < size; ++j) {
                Node<I> nextNode = nodes.get(j);
                
                BitSet intersection = (BitSet) currentNode.tidSet.clone();
                
                intersection.and(nextNode.tidSet);
                
                int supportCount = intersection.cardinality();
                
                if (supportCount >= minimumSupportCount) {
                    suffixNodes.add(new Node<>(nextNode.item,
                                               intersection,
                                               supportCount));
                }
            }
            
            if (!suffixNodes.isEmpty()) {
                mineImpl(prefix,
                         suffixNodes,
                         minimumSupportCount,
                         result,
                         supportCountMap);
            }
            
            prefix.removeLast();
        }
    }
}
