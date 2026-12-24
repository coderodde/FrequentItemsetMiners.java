package io.github.coderodde.data.mining.frequentitemsets;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;

/**
 * Defines the list of transactions/item sets.
 * 
 * @param <I> the item data type.
 */
public final class ItemSetList<I extends Comparable<? super I>>
        implements Iterable<ItemSet<I>>{
    
    private final List<ItemSet<I>> itemsets;
    
    public ItemSetList() {
        itemsets = new ArrayList<>();
    }
    
    public ItemSetList(int capacity) {
        itemsets = new ArrayList<>(capacity);
    }
    
    public void addItemSet(ItemSet<I> itemSet) {
        itemsets.add(Objects.requireNonNull(itemSet));
    }
    
    public void addItemSetList(ItemSetList<I> itemSetList) {
        itemsets.addAll(itemSetList.itemsets);
    }
    
    public boolean isEmpty() {
        return itemsets.isEmpty();
    }
    
    public int size() {
        return itemsets.size();
    }

    @Override
    public Iterator<ItemSet<I>> iterator() {
        return itemsets.iterator();
    }
    
    @Override
    public boolean equals(Object o) {
        if (o == this) {
            return true;
        }
        
        if (!(o instanceof ItemSetList<?> other)) {
            return false;
        }
        
        return itemsets.equals(other.itemsets);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(itemsets);
    }
}
