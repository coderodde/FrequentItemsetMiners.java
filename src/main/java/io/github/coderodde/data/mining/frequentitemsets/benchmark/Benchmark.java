package io.github.coderodde.data.mining.frequentitemsets.benchmark;

import io.github.coderodde.data.mining.frequentitemsets.AprioriFrequentItemsetMiner;
import io.github.coderodde.data.mining.frequentitemsets.FrequentItemSetData;
import io.github.coderodde.data.mining.frequentitemsets.ItemSet;
import io.github.coderodde.data.mining.frequentitemsets.ItemSetList;
import io.github.coderodde.data.mining.frequentitemsets.MinimumSupport;
import java.util.Random;

/**
 *
 */
public final class Benchmark {
    
    private static final int TRANSACTIONS              = 1000;
    private static final int MAXIMUM_ITEMS             = 10; 
    private static final int UPPER_BOUND               = 20;
    private static final Random RANDOM                 = new Random(13L);
    private static final ItemSetList<Integer> DATABASE = createRandomDatabase();
    
    private static final MinimumSupport MINIMUM_SUPPORT = 
                     new MinimumSupport(0.03);
    
    private Benchmark() {}
    
    public static void main(String[] args) {
        warmup();
        benchmark();
    }
    
    private static void warmup() {
        benchmarkImpl(false);
    }
    
    private static void benchmark() {
        benchmarkImpl(true);
    }
    
    private static void benchmarkImpl(boolean doPrint) {
        long startTime = System.currentTimeMillis();
        
        FrequentItemSetData<Integer> data1 = 
            new AprioriFrequentItemsetMiner<Integer>().mine(DATABASE, 
                                                            MINIMUM_SUPPORT);
        
        long duration = System.currentTimeMillis() - startTime;
        
        if (doPrint) {
            System.out.println("Apriori in " + duration + " ms.");
            System.out.println("Apriori data: ");
            System.out.println(data1);
        }
    }
    
    private static ItemSetList<Integer> createRandomDatabase() {
        ItemSetList<Integer> database = new ItemSetList<>(TRANSACTIONS);
        
        for (int i = 0; i < TRANSACTIONS; ++i) {
            database.addItemSet(createRandomTransaction());
        }
        
        return database;
    }
    
    private static ItemSet<Integer> createRandomTransaction() {
        int capacity = 1 + RANDOM.nextInt(MAXIMUM_ITEMS);
        
        ItemSet<Integer> transaction = new ItemSet<>(capacity);
        
        for (int i = 0; i < capacity; ++i) {
            transaction.add(RANDOM.nextInt(UPPER_BOUND));
        }
        
        return transaction;
    }
}
