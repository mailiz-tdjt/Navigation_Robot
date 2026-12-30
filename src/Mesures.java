package navigation_robot;

import java.util.Random;

public class Mesures {

    public static void main(String[] args) {

        int[] tailles = {60, 120, 250, 500, 1000};
        Planificateur.Algorithme[] algos = {
            Planificateur.Algorithme.BFS,
            Planificateur.Algorithme.A_ETOILE,
            Planificateur.Algorithme.A_ETOILE_PONDERE,
            Planificateur.Algorithme.REPARATION_LOCALE
        };

        for (int m : tailles) {
            Random hasard = new Random(1);
            CarteObstacles carte = new CarteObstacles(m * m);
            Planificateur planif = new Planificateur(m, carte);
            int but = m * m - 1;

            // [algorithme][0 = temps, 1 = cases, 2 = longueur]
            double[][] total = new double[algos.length][3];
            int[] nombre = new int[algos.length];
            int essais = 0;

            for (int k = -10; k < 50; k++) {   // k < 0 : échauffement
                carte.vider();
                while (carte.nombre() < (int) (m * m * 0.22)) {
                    int i = hasard.nextInt(m * m);
                    if (i != 0 && i != but) carte.poser(i);
                }

                Planificateur.Resultat initial =
                        planif.executer(0, but, Planificateur.Algorithme.A_ETOILE);
                if (initial.chemin == null) continue;

                // même obstacle pour tous les algorithmes
                carte.poser(initial.chemin[initial.chemin.length / 2]);

                Planificateur.Resultat[] res = new Planificateur.Resultat[algos.length];
                for (int j = 0; j < 3; j++) {
                    res[j] = planif.executer(0, but, algos[j]);
                }
                res[3] = planif.planifier(
                        0, but, initial.chemin, 0, Planificateur.Evenement.BLOCAGE, false);

                if (k < 0 || res[0].chemin == null) continue;
                essais++;

                for (int j = 0; j < algos.length; j++) {
                    // réparation échouée (recherche complète à la place) : non comptée
                    if (res[j].chemin == null || res[j].algorithme != algos[j]) continue;
                    nombre[j]++;
                    total[j][0] += res[j].millisecondes;
                    total[j][1] += res[j].casesExplorees;
                    total[j][2] += res[j].longueur;
                }
            }

            System.out.printf("%nGrille %d x %d | T(m) = %.1f ms | %d essais | memoire = %d Ko%n",
                    m, m, planif.limiteMs(), essais, planif.memoireKo());
            System.out.printf("%-18s | %8s | %10s | %8s | %8s%n",
                    "Algorithme", "ms", "cases", "longueur", "reussis");

            for (int j = 0; j < algos.length; j++) {
                int n = Math.max(1, nombre[j]);
                System.out.printf("%-18s | %8.3f | %10.0f | %8.1f | %8d%n",
                        algos[j], total[j][0] / n, total[j][1] / n, total[j][2] / n, nombre[j]);
            }
        }
    }
}