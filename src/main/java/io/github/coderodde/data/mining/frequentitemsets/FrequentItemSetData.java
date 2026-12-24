package io.github.coderodde.data.mining.frequentitemsets;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Represents the frequent itemset mining results.
 * 
 * @param <I> the item data type.
 */
public final class FrequentItemSetData<I extends Comparable<? super I>> {
    
    private final ItemSetList<I>           itemsets;
    private final Map<ItemSet<I>, Integer> supportCountMap;
    private final MinimumSupport           minimumSupport;
    private final int                      transactionCount;
    
    FrequentItemSetData(ItemSetList<I>           itemsets,
                        Map<ItemSet<I>, Integer> supportCountMap,
                        MinimumSupport           minimumSupport,
                        int                      numberOfTransactions) {
        
        this.itemsets         = itemsets;
        this.supportCountMap  = supportCountMap;
        this.minimumSupport   = minimumSupport;
        this.transactionCount = numberOfTransactions;
    }
    
    public ItemSetList<I> getItemSetList() {
        return itemsets;
    }
    
    public Map<ItemSet<I>, Integer> getSupportCountMap() {
        return Collections.unmodifiableMap(supportCountMap);
    }
    
    public MinimumSupport getMinimumumSupport() {
        return minimumSupport;
    }
    
    public int getTransactionCount() {
        return transactionCount;
    }
    
    public double getSupport(ItemSet<I> itemset) {
        return 1.0 * supportCountMap.get(itemset) / transactionCount;
    }
    
    @Override
    public boolean equals(Object o) {
        if (o == this) {
            return true;
        }
        
        if (!(o instanceof FrequentItemSetData<?> other)) {
            return false;
        }
        
        if (itemsets.size() != other.itemsets.size()) {
            return false;
        }
        
        List<ItemSet<I>> list1 = new ArrayList<>(itemsets.size());
        List<ItemSet<I>> list2 = new ArrayList<>(itemsets.size());
        
        for (ItemSet<I> itemset : itemsets) {
            list1.add(itemset);
        }
        
        for (ItemSet<?> itemset : other.itemsets) {
            list2.add((ItemSet<I>) itemset);
        }
        
        Collections.sort(list1);
        Collections.sort(list2);
        
        if (!list1.equals(list2)) {
            return false;
        }
        
        return transactionCount == other.transactionCount
            && minimumSupport .equals(other.minimumSupport)
            && supportCountMap.equals(other.supportCountMap);
    }

    @Override
    public int hashCode() {
        return Objects.hash(supportCountMap,
                            minimumSupport,
                            transactionCount);
    }
    
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        
        sb.append("Database size: ")
          .append(transactionCount)
          .append('\n');
        
        sb.append("Frequent itemsets: ")
          .append(itemsets.size())
          .append('\n');
        
        sb.append("Minimum support: ")
          .append(minimumSupport.value())
          .append('\n');
        
        for (ItemSet<I> itemset : itemsets) {
            sb.append(itemset)
              .append(", support count: ")
              .append(supportCountMap.get(itemset))
              .append(", support: ")
              .append(getSupport(itemset))
              .append('\n');
        }
        
        return sb.toString();
    }
}
