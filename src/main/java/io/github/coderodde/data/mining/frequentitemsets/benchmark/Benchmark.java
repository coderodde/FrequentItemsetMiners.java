package io.github.coderodde.data.mining.frequentitemsets.benchmark;

import io.github.coderodde.data.mining.frequentitemsets.AprioriFrequentItemsetMiner;
import io.github.coderodde.data.mining.frequentitemsets.FPGrowthFrequentItemsetMiner;
import io.github.coderodde.data.mining.frequentitemsets.FrequentItemSetData;
import io.github.coderodde.data.mining.frequentitemsets.ItemSet;
import io.github.coderodde.data.mining.frequentitemsets.ItemSetList;
import io.github.coderodde.data.mining.frequentitemsets.MinimumSupport;
import static io.github.coderodde.data.mining.frequentitemsets.Misc.createRandomDatabase;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 *
 */
public final class Benchmark {
    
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
            printItemsets(data1);
//            System.out.println(
//                convertItemSetListToStrings(
//                    data1.getItemSetList()));
        }
        
        startTime = System.currentTimeMillis();
        
        FrequentItemSetData<Integer> data2 = 
            new FPGrowthFrequentItemsetMiner<Integer>().mine(DATABASE, 
                                                             MINIMUM_SUPPORT);
        
        duration = System.currentTimeMillis() - startTime;
        
        if (doPrint) {
            System.out.println("===");
            System.out.println("FP growth in " + duration + " ms.");
            System.out.println("FP grows data: ");
            printItemsets(data2);
//            System.out.println(
//                convertItemSetListToStrings(
//                    data2.getItemSetList()));
            
            System.out.println();
            System.out.println("Algorithms agree: " + (data1.equals(data2)));
        }
    }
    
    private static <I extends Comparable<? super I>> List<List<I>> 
        convertItemSetListToLists(ItemSetList<I> itemsetList) {
        
        List<List<I>> main = new ArrayList<>(itemsetList.size());
        
        for (ItemSet<I> itemset : itemsetList) {
            List<I> list = new ArrayList<>(itemset);
            Collections.sort(list);
            main.add(list);
        }
        
        main.sort((a, b) -> {
            int length = Math.min(a.size(), b.size());
            
            for (int i = 0; i < length; ++i) {
                int cmp = a.get(i).compareTo(b.get(i));
                
                if (cmp != 0) {
                    return cmp;
                }
            }
            
            return Integer.compare(a.size(), b.size());
        });
        
        return main;
    }
        
    private static <I extends Comparable<? super I>> 
        void printItemsets(FrequentItemSetData<I> data) {
        
        List<List<I>> main = convertItemSetListToLists(data.getItemSetList());
        
        int maxLength = Integer.toString(main.size()).length();
        
        String fmt = "%" + maxLength + "d: %s";
        
        for (int i = 0; i < main.size(); ++i) {
            String s = String.format(fmt, i + 1, main.get(i));
            
            s = s.replace('[', '{').replace(']', '}');
            
            System.out.println(s);
        }
    }
}
