package io.github.coderodde.data.mining.frequentitemsets.benchmark;

import io.github.coderodde.data.mining.frequentitemsets.AprioriFrequentItemsetMiner;
import io.github.coderodde.data.mining.frequentitemsets.EclatFrequentItemsetMiner;
import io.github.coderodde.data.mining.frequentitemsets.FPGrowthFrequentItemsetMiner;
import io.github.coderodde.data.mining.frequentitemsets.FrequentItemSetData;
import io.github.coderodde.data.mining.frequentitemsets.ItemSet;
import io.github.coderodde.data.mining.frequentitemsets.ItemSetList;
import io.github.coderodde.data.mining.frequentitemsets.MinimumSupport;
import static io.github.coderodde.data.mining.frequentitemsets.Misc.createRandomDatabase;
import java.util.ArrayList;
import java.util.List;

public final class Benchmark {
    
    private static final ItemSetList<Integer> DATABASE = createRandomDatabase();
    
    private static final MinimumSupport MINIMUM_SUPPORT = 
                     new MinimumSupport(0.03);

    private Benchmark() {}
    
    public static void main(String[] args) {
        warmup();
        benchmark();
    }
    
    /**
     * Warmups the benchmark.
     */
    private static void warmup() {
        benchmarkImpl(false);
    }
    
    /**
     * Benchmarks the miners.
     */
    private static void benchmark() {
        benchmarkImpl(true);
    }
    
    /**
     * Implements the benchmark.
     * 
     * @param doPrint set to {@code true} if need for printing the results.
     */
    private static void benchmarkImpl(boolean doPrint) {
        long startTime = System.currentTimeMillis();
        
        FrequentItemSetData<Integer> data1 = 
            new AprioriFrequentItemsetMiner<Integer>().mine(DATABASE, 
                                                            MINIMUM_SUPPORT);
        
        long duration = System.currentTimeMillis() - startTime;
        
        if (doPrint) {
            System.out.println("Apriori in " + duration + " ms.");
        }
        
        startTime = System.currentTimeMillis();
        
        FrequentItemSetData<Integer> data2 = 
            new EclatFrequentItemsetMiner<Integer>().mine(DATABASE, 
                                                          MINIMUM_SUPPORT);
        
        duration = System.currentTimeMillis() - startTime;
        
        if (doPrint) {
            System.out.println("Eclat in " + duration + " ms.");
        }
        
        startTime = System.currentTimeMillis();
        
        FrequentItemSetData<Integer> data3 = 
            new FPGrowthFrequentItemsetMiner<Integer>().mine(DATABASE, 
                                                             MINIMUM_SUPPORT);
        
        duration = System.currentTimeMillis() - startTime;
        
        if (doPrint) {
            System.out.println("FP growth in " + duration + " ms.");
            
            boolean eq = data1.equals(data2) && data1.equals(data3);
            
            if (!eq) {
                System.err.println("Algorithms did not agree!");
                System.exit(1);
                return;
            }
            
            System.out.println();
            System.out.println("Algorithms agree: " + eq);
            System.out.println();
            printItemsets(data1);
        }
    }
        
    /**
     * Pretty-prints the data in {@code data}.
     * 
     * @param data the frequent itemset data object to pretty-print.
     */
    private static void printItemsets(FrequentItemSetData<Integer> data) {
        
        List<OutputLine> outputLines = 
            new ArrayList<>(data.getItemSetList().size());
        
        loadOutputLines(outputLines, data);
        
        int maximumLineNumberStringLength = 
            Integer.toString(outputLines.size()).length();
        
        int maximumItemSetStringLength = 
            getMaximumItemSetStringLength(outputLines);
        
        int maximumSupportCountStringLength = 
            getMaximumSupportCountStringLength(outputLines, data);
        
        int maximumSupportStringLength = 
            getMaximumSupportStringLength(outputLines, data);
        
        String fmt = "%"
                   + maximumLineNumberStringLength
                   + "d: %"
                   + maximumItemSetStringLength
                   + "s"
                   + " support count: %"
                   + maximumSupportCountStringLength
                   + "d, support: %."
                   + maximumSupportStringLength
                   + "f";
        
        for (int i = 0; i < outputLines.size(); ++i) {
            OutputLine ol = outputLines.get(i);
            
            System.out.println(fmt.formatted((i + 1),
                                             ol.itemset(),
                                             ol.supportCount(),
                                             ol.support()));
        }
    }
        
    /**
     * Loads the {@code data} into the list of output line records.
     * 
     * @param outputLines the target output line list.
     * @param data        the frequent itemset data.
     */
    private static void loadOutputLines(List<OutputLine> outputLines,
                                        FrequentItemSetData<Integer> data) {
        for (ItemSet<Integer> itemset : data.getItemSetList()) {
            OutputLine ol = 
                    new OutputLine(itemset,
                                   data.getSupportCountMap().get(itemset),
                                   data.getSupport(itemset));
            
            outputLines.add(ol);
        }
        
        outputLines.sort((a, b) -> {
            int cmp = Integer.compare(b.supportCount(),
                                      a.supportCount());
            
            if (cmp != 0) {
                return cmp;
            }
            
            return a.itemset().compareTo(b.itemset());
        });
    }
     
    /**
     * Returns the maximum length of the string for itemsets in  {@code data}.
     * 
     * @param outputLines the list of output lines.
     * @param data        the frequent itemset data object.
     * 
     * @return the maximum length of the string for itemsets in {@code data}.
     */   
    private static int 
        getMaximumItemSetStringLength(List<OutputLine> outputLines) {
            
        int maxLength = 0;
        
        for (OutputLine ol : outputLines) {
            maxLength = Math.max(maxLength, ol.itemset.toString().length());
        }
        
        return maxLength;
    }
       
    /**
     * Returns the maximum length of the string for support counts in 
     * {@code data}.
     * 
     * @param outputLines the list of output lines.
     * @param data        the frequent itemset data object.
     * 
     * @return the maximum length of the string for support counts in 
     *         {@code data}.
     */
    private static int 
        getMaximumSupportCountStringLength(List<OutputLine> outputLines,
                                           FrequentItemSetData<Integer> data) {
            
        int maxLength = 0;
    
        for (OutputLine ol : outputLines) {
            String str = data.getSupportCountMap().get(ol.itemset).toString();
            maxLength  = Math.max(maxLength, str.length());
        }
        
        return maxLength;
    }

    /**
     * Returns the maximum length of the string for support values in 
     * {@code data}.
     * 
     * @param outputLines the list of output lines.
     * @param data        the frequent itemset data object.
     * 
     * @return the maximum length of the string for support values in 
     *         {@code data}.
     */
    private static int 
        getMaximumSupportStringLength(List<OutputLine> outputLines,
                                      FrequentItemSetData<Integer> data) {
            
        int maxLength = 0;
    
        for (OutputLine ol : outputLines) {
            int length = Double.toString(data.getSupport(ol.itemset)).length();
            maxLength  = Math.max(maxLength, 
                                  length);
        }
        
        return maxLength;
    }
    
    private static final record OutputLine(ItemSet<Integer> itemset,
                                           int supportCount,
                                           double support) {}
}
