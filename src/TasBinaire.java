package navigation_robot;

import java.util.Arrays;

public class TasBinaire {

    private long[] donnees;
    private int taille = 0;

    public TasBinaire(int capaciteInitiale) {
        donnees = new long[Math.max(16, capaciteInitiale)];
    }

    public void vider() {
        taille = 0;
    }

    public boolean estVide() {
        return taille == 0;
    }

    public int capacite() {
        return donnees.length;
    }

    public void ajouter(long cle) {

        if (taille == donnees.length) {
            donnees = Arrays.copyOf(donnees, taille * 2);
        }

        int i = taille++;

        while (i > 0) {
            int parent = (i - 1) >>> 1;
            if (donnees[parent] <= cle) {
                break;
            }
            donnees[i] = donnees[parent];
            i = parent;
        }
        donnees[i] = cle;
    }

    public long extraireMin() {

        long min = donnees[0];
        long dernier = donnees[--taille];

        if (taille > 0) {

            int i = 0;
            int moitie = taille >>> 1;

            while (i < moitie) {
                int fils = 2 * i + 1;
                if (fils + 1 < taille && donnees[fils + 1] < donnees[fils]) {
                    fils++;
                }
                if (donnees[fils] >= dernier) {
                    break;
                }
                donnees[i] = donnees[fils];
                i = fils;
            }
            donnees[i] = dernier;
        }

        return min;
    }
}