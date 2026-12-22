package frootloops.versus.mod.environment.worldgen.aquifer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

/** Where the sea's floodedness says it doesn't depend on the surface noise, it doesn't. */
class SurfaceNoiseTest {

    private static final double MOST = 1.4;

    @Test
    void theFloodednessIsTheSameWhateverTheNoiseWhereItIsNotNeeded() {
        Random random = new Random(5);
        int without = 0, with = 0;
        for (int i = 0; i < 400_000; i++) {
            int y = random.nextInt(-31, 64);
            double depth = random.nextDouble(-0.2, 1), continentalness = random.nextGaussian() * 0.4, entrances = random.nextGaussian() * 0.4;
            double ridge = random.nextGaussian() * 0.4;
            double at0 = AquiferFormulas.seaFloodedness(y, depth, continentalness, entrances, entrances, ridge, 0);
            boolean needed = AquiferFormulas.needsSurface(y, depth, continentalness, entrances, MOST);
            for (double surface : new double[] {MOST, -MOST, random.nextDouble(-MOST, MOST)}) {
                double there = AquiferFormulas.seaFloodedness(y, depth, continentalness, entrances, entrances, ridge, surface);
                if (!needed) assertTrue(at0 == there, "y " + y + " depth " + depth + " c " + continentalness + " e " + entrances + ": " + at0 + ", " + there);
            }
            if (needed) with++;
            else without++;
        }
        assertTrue(without > with, "needed at " + with + ", not at " + without);
    }

    @Test
    void itIsNeededInTheSeaAndNotDeepUnderLand() {
        assertTrue(AquiferFormulas.needsSurface(50, -0.1, -0.5, 1, MOST));
        assertTrue(AquiferFormulas.needsSurface(0, 0.09, 0.2, -1, MOST) || AquiferFormulas.needsSurface(0, 0.07, 0.2, -1, MOST));
        assertFalse(AquiferFormulas.needsSurface(0, 0.6, 0.5, -1, MOST));
        assertEquals(0.0, AquiferFormulas.seaFloodedness(0, 0.6, 0.5, -1, -1, 1, 1), 0.0);
    }
}
