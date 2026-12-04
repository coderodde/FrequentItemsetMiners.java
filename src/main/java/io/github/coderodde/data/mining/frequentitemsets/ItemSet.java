package io.github.coderodde.data.mining.frequentitemsets;

import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

/**
 *
 */
public final class ItemSet<I> implements Iterable<I> {
    
    private final Set<I> set;
    
    public ItemSet(int capacity) {
        set = new HashSet<>(capacity);
    }
    
    public ItemSet(I initialValue) {
        set = new HashSet<>();
        
        add(initialValue);
    }

    public void add(I item) {
        set.add(item);
    }
    
    public int size() {
        return set.size();
    }
    
    @Override
    public Iterator<I> iterator() {
        return set.iterator();
    }
    
    public boolean containsAll(ItemSet<I> other) {
        return set.containsAll(other.set);
    }
}
