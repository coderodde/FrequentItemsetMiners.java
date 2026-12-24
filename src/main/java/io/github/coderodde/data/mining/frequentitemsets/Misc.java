package io.github.coderodde.data.mining.frequentitemsets;

import java.util.Random;

/**
 * Miscellaneous facilities.
 */
public final class Misc {
    
    private static final int TRANSACTIONS              = 3000;
    private static final int MAXIMUM_ITEMS             = 15; 
    private static final int UPPER_BOUND               = 20;
    private static final Random RANDOM                 = new Random(13L);
    private Misc() {}
    
    public static ItemSetList<Integer> createRandomDatabase() {
        ItemSetList<Integer> database = new ItemSetList<>(TRANSACTIONS);
        
        for (int i = 0; i < TRANSACTIONS; ++i) {
            database.addItemSet(createRandomTransaction());
        }
        
        return database;
    }
    
    public static ItemSet<Integer> createRandomTransaction() {
        int capacity = 1 + RANDOM.nextInt(MAXIMUM_ITEMS);
        
        ItemSet<Integer> transaction = new ItemSet<>(capacity);
        
        for (int i = 0; i < capacity; ++i) {
            transaction.add(RANDOM.nextInt(UPPER_BOUND));
        }
        
        return transaction;
    }
}
