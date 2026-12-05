package io.github.coderodde.data.mining.frequentitemsets;

import java.util.Collections;
import java.util.Map;

/**
 *
 */
public final class FrequentItemSetData<I> {
    
    private final ItemSetList<I>           itemsets;
    private final Map<ItemSet<I>, Integer> supportCountMap;
    private final MinimumSupport           minimumSupport;
    private final int                      transactionCount;
    
    private static final FrequentItemSetData<?> EMPTY = 
                     new FrequentItemSetData<>(new ItemSetList<>(),
                                               Map.of(), 
                                               new MinimumSupport(1.0), 
                                               0);
    
    FrequentItemSetData(ItemSetList<I>           itemsets,
                        Map<ItemSet<I>, Integer> supportCountMap,
                        MinimumSupport           minimumSupport,
                        int                      numberOfTransactions) {
        
        this.itemsets         = itemsets;
        this.supportCountMap  = supportCountMap;
        this.minimumSupport   = minimumSupport;
        this.transactionCount = numberOfTransactions;
    }
    
    public static <I> FrequentItemSetData<I> empty() {
        return (FrequentItemSetData<I>) EMPTY;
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
