package io.github.coderodde.data.mining.frequentitemsets;

import static io.github.coderodde.data.mining.frequentitemsets.Misc.createRandomDatabase;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class FrequentItemsetMinerTest {

    @Test
    public void compareMiners() {
        ItemSetList<Integer> database = createRandomDatabase();
        MinimumSupport minimumSupport = new MinimumSupport(0.05);
        
        FrequentItemsetMiner<Integer> miner1 = 
                new AprioriFrequentItemsetMiner<>();
        
        FrequentItemsetMiner<Integer> miner2 =
                new FPGrowthFrequentItemsetMiner<>();
        
        FrequentItemsetMiner<Integer> miner3 = 
                new EclatFrequentItemsetMiner<>();
        
        FrequentItemSetData<Integer> data1 = miner1.mine(database, 
                                                         minimumSupport);
        
        FrequentItemSetData<Integer> data2 = miner2.mine(database, 
                                                         minimumSupport);
        
        FrequentItemSetData<Integer> data3 = miner3.mine(database, 
                                                         minimumSupport);
        
        assertEquals(data1, data2);
        assertEquals(data1, data3);
    }
}
