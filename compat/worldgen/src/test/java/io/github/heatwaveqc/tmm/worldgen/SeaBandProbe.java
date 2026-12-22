package io.github.heatwaveqc.tmm.worldgen;
import static io.github.heatwaveqc.tmm.worldgen.SafeSpawnSearch.*;
public class SeaBandProbe {
    public static void main(String[] args) {
        Settings s=Settings.defaults();
        for (int[] band : new int[][]{{-64,320},{60,68}}) {
            var o=new NoiseColumnOracle((x,y,z)->0,band[0],band[1],62,1500,60000000,700000);
            long start=System.nanoTime();
            var result=find(new Point(0,0),42,s,o,p->true,p->true,p->false);
            System.out.printf("[%d,%d) %s tile probes %d columns %d samples %d elapsed %.1f ms%n",band[0],band[1],result.status(),result.probes(),o.cachedColumns(),o.samples(),(System.nanoTime()-start)/1e6);
        }
    }
}
