package navigation_robot;

import java.util.Arrays;
import java.util.HashMap;

public class Planificateur {

    public enum Algorithme {
        BFS("BFS"),
        A_ETOILE("A*"),
        A_ETOILE_PONDERE("A* pondéré"),
        REPARATION_LOCALE("Réparation locale");

        private final String nom;

        Algorithme(String nom) {
            this.nom = nom;
        }

        @Override
        public String toString() {
            return nom;
        }
    }

    public enum Evenement {
        INITIAL,
        BLOCAGE,
        DISPARITION
    }

    public static class Resultat {

        public int[] chemin = null;
        public int longueur = -1;
        public int casesExplorees = 0;
        public double millisecondes = 0;
        public boolean tempsDepasse = false;
        public Algorithme algorithme;
        public String raison = "";
        public int idRecherche = 0;

        public String resumeCourt() {
            if (chemin == null) {
                return algorithme + " : " + (tempsDepasse ? "temps dépassé" : "aucun chemin");
            }
            return String.format(
                    "%s : %d déplacements | %d cases explorées | %.3f ms",
                    algorithme, longueur, casesExplorees, millisecondes
            );
        }

        public String detail() {
            return resumeCourt() + (raison.isEmpty() ? "" : "  —  " + raison);
        }
    }

    private static class Choix {
        Algorithme algorithme;
        String raison;

        Choix(Algorithme algorithme, String raison) {
            this.algorithme = algorithme;
            this.raison = raison;
        }
    }

    private static final int[] DL = {-1, 1, 0, 0};
    private static final int[] DC = {0, 0, -1, 1};

    private static final long MASQUE_INDEX = 0xFFFFFL;

    private final int m;
    private final CarteObstacles carte;

    private final int[] etat;
    private final int[] cout;
    private final byte[] dir;
    private final int[] file;
    private final TasBinaire tas;
    private int idRecherche = 0;

    private long nombreCalculs = 0;
    private long totalNanos = 0;

    public Planificateur(int m, CarteObstacles carte) {

        this.m = m;
        this.carte = carte;

        int n = m * m;
        etat = new int[n];
        cout = new int[n];
        dir = new byte[n];
        file = new int[n];
        tas = new TasBinaire(4 * m);
    }

    public double limiteMs() {
        return 60.0 + m * Math.log(m / 60.0);
    }

    public double moyenneMs() {
        return nombreCalculs == 0 ? 0 : (totalNanos / 1_000_000.0) / nombreCalculs;
    }

    public long nombreCalculs() {
        return nombreCalculs;
    }

    public void reinitialiserStats() {
        nombreCalculs = 0;
        totalNanos = 0;
    }

    public long memoireKo() {
        long n = (long) m * m;
        long octets = n * 13L + (long) tas.capacite() * 8L + carte.memoireOctets();
        return octets / 1024;
    }

    private int manhattan(int a, int b) {
        return Math.abs(a / m - b / m) + Math.abs(a % m - b % m);
    }

    private Choix choisirAlgorithme(int depart, int but) {

        double densite = (double) carte.nombre() / ((double) m * m);
        int distance = manhattan(depart, but);

        if (distance <= 10) {
            return new Choix(Algorithme.BFS,
                    "destination proche (" + distance + " cases) : BFS suffit, sans coût de tas");
        }
        if (densite > 0.35) {
            return new Choix(Algorithme.BFS,
                    String.format("grille très encombrée (%.0f %%) : l'heuristique guide mal, BFS plus léger",
                            densite * 100));
        }
        return new Choix(Algorithme.A_ETOILE,
                String.format("grille dégagée (%.0f %% d'obstacles) : A* guidé par l'heuristique",
                        densite * 100));
    }

    public String decrireStrategie(int depart, int but) {
        Choix c = choisirAlgorithme(depart, but);
        return c.algorithme + " — " + c.raison;
    }

    public Resultat planifier(
            int depart,
            int but,
            int[] cheminActuel,
            int indexActuel,
            Evenement evenement,
            boolean optimalExige
    ) {

        long debut = System.nanoTime();
        long budget = (long) (limiteMs() * 1_000_000.0 * 0.8);
        long limite = debut + budget;

        Resultat r = null;

        if (!optimalExige && evenement == Evenement.BLOCAGE && cheminActuel != null) {
            r = reparerLocalement(cheminActuel, indexActuel, limite);
            if (r != null) {
                r.raison = "obstacle sur le chemin : seul le détour est recalculé (zone réduite)";
            }
        }

        if (r == null) {

            Choix choix = choisirAlgorithme(depart, but);

            long limitePrimaire = debut + (long) (budget * 0.6);
            r = chercher(depart, but, choix.algorithme, 1, limitePrimaire, 0, m - 1, 0, m - 1);
            r.raison = choix.raison;

            if (r.chemin == null && r.tempsDepasse) {

                int dejaExplorees = r.casesExplorees;
                String ancien = choix.algorithme.toString();

                r = chercher(depart, but, Algorithme.A_ETOILE_PONDERE, 3, limite, 0, m - 1, 0, m - 1);
                r.casesExplorees += dejaExplorees;
                r.raison = ancien + " trop lent : bascule vers A* pondéré";
            }
        }

        long duree = System.nanoTime() - debut;
        r.millisecondes = duree / 1_000_000.0;

        nombreCalculs++;
        totalNanos += duree;

        return r;
    }

    public boolean existeChemin(int depart, int but) {
        return chercher(depart, but, Algorithme.BFS, 1, Long.MAX_VALUE, 0, m - 1, 0, m - 1).chemin != null;
    }

    public Resultat executer(int depart, int but, Algorithme algorithme) {
        int poids = (algorithme == Algorithme.A_ETOILE_PONDERE) ? 3 : 1;
        Resultat r = chercher(depart, but, algorithme, poids, Long.MAX_VALUE, 0, m - 1, 0, m - 1);
        r.raison = "";
        return r;
    }

    public boolean estAtteinte(int index, int id) {
        return (etat[index] >> 1) == id;
    }

    private Resultat reparerLocalement(int[] cheminActuel, int index, long limite) {

        int[] courant = Arrays.copyOfRange(cheminActuel, index, cheminActuel.length);
        int explorees = 0;
        int dernierId = idRecherche;
        long debut = System.nanoTime();

        for (int essai = 0; essai < 6; essai++) {

            int b = -1;
            for (int i = 1; i < courant.length; i++) {
                if (carte.est(courant[i])) {
                    b = i;
                    break;
                }
            }

            if (b < 0) {
                Resultat r = new Resultat();
                r.chemin = supprimerBoucles(courant);
                r.longueur = r.chemin.length - 1;
                r.casesExplorees = explorees;
                r.algorithme = Algorithme.REPARATION_LOCALE;
                r.idRecherche = dernierId;
                r.millisecondes = (System.nanoTime() - debut) / 1_000_000.0;
                return r;
            }

            int a = b - 1;
            int j = b + 1;
            while (j < courant.length && carte.est(courant[j])) {
                j++;
            }
            if (j >= courant.length) {
                return null;
            }

            int marge = Math.max(6, m / 10);
            int la = courant[a] / m, ca = courant[a] % m;
            int lj = courant[j] / m, cj = courant[j] % m;

            int lMin = Math.max(0, Math.min(la, lj) - marge);
            int lMax = Math.min(m - 1, Math.max(la, lj) + marge);
            int cMin = Math.max(0, Math.min(ca, cj) - marge);
            int cMax = Math.min(m - 1, Math.max(ca, cj) + marge);

            Resultat detour = chercher(courant[a], courant[j], Algorithme.A_ETOILE, 1,
                    limite, lMin, lMax, cMin, cMax);

            explorees += detour.casesExplorees;
            dernierId = detour.idRecherche;

            if (detour.chemin == null) {
                return null;
            }

            int reste = courant.length - j - 1;
            int[] nouveau = new int[a + detour.chemin.length + reste];
            System.arraycopy(courant, 0, nouveau, 0, a);
            System.arraycopy(detour.chemin, 0, nouveau, a, detour.chemin.length);
            System.arraycopy(courant, j + 1, nouveau, a + detour.chemin.length, reste);
            courant = nouveau;
        }

        return null;
    }

    private static int[] supprimerBoucles(int[] p) {
        HashMap<Integer, Integer> position = new HashMap<>();
        int[] res = new int[p.length];
        int n = 0;
        for (int c : p) {
            Integer k = position.get(c);
            if (k != null) {
                for (int i = k + 1; i < n; i++) {
                    position.remove(res[i]);
                }
                n = k + 1;
            } else {
                position.put(c, n);
                res[n++] = c;
            }
        }
        return Arrays.copyOf(res, n);
    }

    private void nouvelleRecherche() {
        idRecherche++;
        if (idRecherche > 1_000_000_000) {
            Arrays.fill(etat, 0);
            idRecherche = 1;
        }
    }

    private static long cle(int f, int h, int index) {
        return ((long) f << 40) | ((long) h << 20) | index;
    }

    private Resultat chercher(
            int depart,
            int but,
            Algorithme algo,
            int poids,
            long limite,
            int lMin,
            int lMax,
            int cMin,
            int cMax
    ) {

        long debut = System.nanoTime();

        Resultat r = new Resultat();
        r.algorithme = algo;

        nouvelleRecherche();
        int vu = 2 * idRecherche;
        int ferme = vu + 1;
        r.idRecherche = idRecherche;

        int lb = but / m;
        int cb = but % m;

        etat[depart] = vu;
        cout[depart] = 0;

        int explorees = 0;
        int iterations = 0;
        boolean trouve = false;

        if (algo == Algorithme.BFS) {

            int tete = 0;
            int queue = 0;
            file[queue++] = depart;

            while (tete < queue) {

                if ((++iterations & 127) == 0 && System.nanoTime() > limite) {
                    r.tempsDepasse = true;
                    break;
                }

                int courant = file[tete++];
                explorees++;

                if (courant == but) {
                    trouve = true;
                    break;
                }

                int l = courant / m;
                int c = courant - l * m;

                for (int d = 0; d < 4; d++) {

                    int nl = l + DL[d];
                    int nc = c + DC[d];

                    if (nl < lMin || nl > lMax || nc < cMin || nc > cMax) {
                        continue;
                    }

                    int voisin = nl * m + nc;

                    if (etat[voisin] >= vu || carte.est(voisin)) {
                        continue;
                    }

                    etat[voisin] = vu;
                    cout[voisin] = cout[courant] + 1;
                    dir[voisin] = (byte) d;
                    file[queue++] = voisin;
                }
            }

        } else {

            tas.vider();

            int h0 = poids * (Math.abs(depart / m - lb) + Math.abs(depart % m - cb));
            tas.ajouter(cle(h0, h0, depart));

            while (!tas.estVide()) {

                if ((++iterations & 127) == 0 && System.nanoTime() > limite) {
                    r.tempsDepasse = true;
                    break;
                }

                long k = tas.extraireMin();
                int courant = (int) (k & MASQUE_INDEX);

                if (etat[courant] == ferme) {
                    continue;
                }
                etat[courant] = ferme;
                explorees++;

                if (courant == but) {
                    trouve = true;
                    break;
                }

                int l = courant / m;
                int c = courant - l * m;

                for (int d = 0; d < 4; d++) {

                    int nl = l + DL[d];
                    int nc = c + DC[d];

                    if (nl < lMin || nl > lMax || nc < cMin || nc > cMax) {
                        continue;
                    }

                    int voisin = nl * m + nc;

                    if (etat[voisin] == ferme || carte.est(voisin)) {
                        continue;
                    }

                    int nouveauCout = cout[courant] + 1;

                    if (etat[voisin] < vu || nouveauCout < cout[voisin]) {
                        etat[voisin] = vu;
                        cout[voisin] = nouveauCout;
                        dir[voisin] = (byte) d;

                        int h = poids * (Math.abs(nl - lb) + Math.abs(nc - cb));
                        tas.ajouter(cle(nouveauCout + h, h, voisin));
                    }
                }
            }
        }

        r.casesExplorees = explorees;
        r.millisecondes = (System.nanoTime() - debut) / 1_000_000.0;

        if (trouve) {

            int longueur = cout[but];
            int[] chemin = new int[longueur + 1];
            int index = but;

            for (int i = longueur; i >= 0; i--) {
                chemin[i] = index;
                if (i > 0) {
                    int d = dir[index];
                    index -= DL[d] * m + DC[d];
                }
            }

            r.chemin = chemin;
            r.longueur = longueur;
        }

        return r;
    }
} 