package navigation_robot;

import java.util.Arrays;

public class CarteObstacles {

    private final long[] bits;
    private int nombre = 0;

    public CarteObstacles(int nombreCases) {
        bits = new long[(nombreCases + 63) >>> 6];
    }

    public boolean est(int i) {
        return (bits[i >>> 6] & (1L << (i & 63))) != 0;
    }

    public void poser(int i) {
        if (!est(i)) {
            bits[i >>> 6] |= (1L << (i & 63));
            nombre++;
        }
    }

    public void retirer(int i) {
        if (est(i)) {
            bits[i >>> 6] &= ~(1L << (i & 63));
            nombre--;
        }
    }

    public void vider() {
        Arrays.fill(bits, 0L);
        nombre = 0;
    }

    public int nombre() {
        return nombre;
    }

    public int memoireOctets() {
        return bits.length * 8;
    }
}