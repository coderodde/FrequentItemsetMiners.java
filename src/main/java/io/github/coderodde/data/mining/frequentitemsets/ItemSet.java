package io.github.coderodde.data.mining.frequentitemsets;

import java.util.AbstractSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

/**
 * Defines a set of items.
 * 
 * @param <I> the item data type.
 */
public final class ItemSet<I extends Comparable<? super I>>
        extends AbstractSet<I>
        implements Iterable<I>,
                   Comparable<ItemSet<I>> {
    
    private final Set<I> set;
    
    public ItemSet(int capacity) {
        set = new HashSet<>(capacity);
    }
    
    public ItemSet(I initialValue) {
        set = new HashSet<>();
        
        add(initialValue);
    }
    
    public ItemSet() {
        set = new HashSet<>();
    }

    public boolean add(I item) {
        set.add(item);
        return true;
    }
    
    public int size() {
        return set.size();
    }
    
    @Override
    public String toString() {
        List<I> list = new ArrayList<>(set);
        
        Collections.sort(list);
        
        return list.toString()
                   .replace('[', '{')
                   .replace(']', '}');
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

    @Override
    public int compareTo(ItemSet<I> o) {
        List<I> list1 = new ArrayList<>(this);
        List<I> list2 = new ArrayList<>(o);
        
        Collections.sort(list1);
        Collections.sort(list2);
        
        int len = Math.min(size(), o.size());
        
        for (int i = 0; i < len; ++i) {
            I a = list1.get(i);
            I b = list2.get(i);
            
            int cmp = a.compareTo(b);
            
            if (cmp != 0) {
                return cmp;
            }
        }
        
        return Integer.compare(size(), o.size());
    }
}
