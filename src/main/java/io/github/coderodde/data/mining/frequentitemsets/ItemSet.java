package io.github.coderodde.data.mining.frequentitemsets;

import java.util.HashSet;
import java.util.Iterator;
import java.util.Objects;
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
    public String toString() {
        return set.toString();
    }
    
    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        
        if (!(obj instanceof ItemSet<?> other)) {
            return false;
        }
        
        return set.equals(other.set);
    }

    @Override
    public int hashCode() {
        return set.hashCode();
    }
    
    @Override
    public Iterator<I> iterator() {
        return set.iterator();
    }
    
    public boolean containsAll(ItemSet<I> other) {
        return set.containsAll(other.set);
    }
}
