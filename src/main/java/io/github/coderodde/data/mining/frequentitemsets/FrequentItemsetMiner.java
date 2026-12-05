package io.github.coderodde.data.mining.frequentitemsets;

/**
 *
 */
public sealed interface FrequentItemsetMiner<I> 
        permits AprioriFrequentItemsetMiner,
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
