package io.github.coderodde.data.mining.frequentitemsets;

/**
 * Defines the common API for the frequent itemset mining algorithms.
 * 
 * @param <I> the item data type.
 */
public sealed interface FrequentItemsetMiner<I extends Comparable<? super I>> 
        permits AprioriFrequentItemsetMiner,
                EclatFrequentItemsetMiner,
                FPGrowthFrequentItemsetMiner {

    /**
     * Mines and returns the frequent itemsets using the {@code minimumSupport}
     * as the minimum support count.
     * 
     * @param database       the list of itemsets to mine.
     * @param minimumSupport the minimum support to use in mining.
     * 
     * @return an object describing the miniming results. 
     */
    public FrequentItemSetData<I> mine(ItemSetList<I> database,
                                       MinimumSupport minimumSupport);
}
