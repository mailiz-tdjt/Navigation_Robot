package navigation_robot;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.Random;
import java.util.function.Consumer;


public class GrilleRobot extends JPanel {

    private final int niveau;
    private int m = 60;

    private final int depart = 0;
    private int but = 60 * 60 - 1;
    private int posRobot = 0;

    private CarteObstacles carte;
    private Planificateur planif;
    private final Random hasard = new Random();

    private final double densite = 0.22;
    private int nombreObstaclesCible;

    private int[] chemin = null;
    private boolean cheminOptimal = false;
    private int indexEtape = 0;
    private int idAffichage = 0;

    private Timer timerDeplacement;
    private Timer timerObstacles;
    private boolean enMouvement = false;
    private boolean attenteChemin = false;
    private final int delaiPasMs = 70;
    private final int periodeObstaclesMs = 500;

    private final Consumer<String> ecouteurStatut;
    private final Consumer<String> ecouteurStats;

    private double tailleCellule = 0;
    private BufferedImage image;
    private int debutX = 0;
    private int debutY = 0;

    private final Color couleurFond = new Color(248, 250, 255);
    private final Color couleurGrille = new Color(220, 228, 240);
    private final Color couleurRobot = new Color(37, 99, 235);
    private final Color couleurDestination = new Color(22, 163, 74);
    private final Color couleurObstacle = new Color(70, 80, 100);
    private final Color couleurExploree = new Color(226, 238, 255);
    private final Color couleurChemin = new Color(245, 158, 11);


    public GrilleRobot(
            int niveau,
            Consumer<String> ecouteurStatut,
            Consumer<String> ecouteurStats
    ) {

        this.niveau = niveau;
        this.ecouteurStatut = ecouteurStatut;
        this.ecouteurStats = ecouteurStats;

        carte = new CarteObstacles(m * m);
        planif = new Planificateur(m, carte);

        setBackground(couleurFond);
        setPreferredSize(new Dimension(600, 600));

        genererObstacles();

        setCursor(new Cursor(Cursor.HAND_CURSOR));
        setToolTipText(niveau >= 2
                ? "Clic droit : destination | Clic gauche : obstacle"
                : "Clic droit : destination");

        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                gererClic(e.getX(), e.getY(), SwingUtilities.isRightMouseButton(e));
            }
        });

        majStats();
    }


    public void changerTaille(int taille) {
        arreter();
        m = taille;
        carte = new CarteObstacles(m * m);
        planif = new Planificateur(m, carte);
        image = null;
        posRobot = depart;
        but = m * m - 1;
        chemin = null;
        indexEtape = 0;
        genererObstacles();
        majStats();
        repaint();
    }


    private void genererObstacles() {

        int cible = (int) (m * m * densite);
        nombreObstaclesCible = cible;

        do {
            carte.vider();

            while (carte.nombre() < cible) {
                int i = hasard.nextInt(m * m);
                if (i != posRobot && i != but) {
                    carte.poser(i);
                }
            }

        } while (!planif.existeChemin(posRobot, but));

        idAffichage = 0;
    }

    private void gererClic(int x, int y, boolean clicDroit) {

        if (tailleCellule == 0 || x < debutX || y < debutY) {
            return;
        }

        int colonne = (int) ((x - debutX) / tailleCellule);
        int ligne = (int) ((y - debutY) / tailleCellule);

        if (ligne >= m || colonne >= m) {
            return;
        }

        int index = ligne * m + colonne;

        if (clicDroit) {
            choisirDestination(index);
            return;
        }

        if (niveau < 2 || index == posRobot || index == but) {
            return;
        }

        int pinceau = Math.max(1, m / 100);
        boolean effacer = carte.est(index);
        boolean gain = false;

        for (int l = ligne; l < Math.min(m, ligne + pinceau); l++) {
            for (int c = colonne; c < Math.min(m, colonne + pinceau); c++) {
                int i = l * m + c;
                if (i == posRobot || i == but) {
                    continue;
                }
                if (!effacer) {
                    carte.poser(i);
                } else if (carte.est(i)) {
                    carte.retirer(i);
                    gain |= peutRaccourcir(i);
                }
            }
        }
        apresChangement(!effacer, gain, null);
    }


    private void choisirDestination(int index) {

        if (index == posRobot || index == but) {
            return;
        }
        if (carte.est(index)) {
            if (m <= 120) {
                notifier("Choisissez une case libre (sans obstacle).");
                return;
            }
            carte.retirer(index);
        }

        but = index;
        chemin = null;
        indexEtape = 0;
        idAffichage = 0;

        if (enMouvement || attenteChemin) {
            replanifier("Nouvelle destination");
        } else {
            notifier("Destination choisie. Cliquez sur « Trouver le chemin ».");
        }
        repaint();
    }

    private int manhattan(int a, int b) {
        return Math.abs(a / m - b / m) + Math.abs(a % m - b % m);
    }


    private boolean peutRaccourcir(int x) {
        if (chemin == null || !cheminOptimal) {
            return true;
        }
        int restant = chemin.length - 1 - indexEtape;
        return manhattan(posRobot, x) + manhattan(x, but) < restant;
    }


    private void apresChangement(boolean obstacleAjoute, boolean gainPossible, String message) {

        if (chemin != null || attenteChemin) {

            boolean replanifier;

            if (attenteChemin) {
                replanifier = true;
            } else if (niveau == 3) {
                replanifier = gainPossible || (obstacleAjoute && cheminBloque());
            } else {
                replanifier = obstacleAjoute && cheminBloque();
            }

            if (replanifier) {
                replanifier(message);
                return;
            }
        }

        if (message != null) {
            notifier(message + (niveau == 3
                    ? " (pas de recalcul nécessaire)"
                    : " (chemin non affecté)"));
        }
        repaint();
    }

    private boolean cheminBloque() {

        if (chemin == null) {
            return false;
        }

        int debut = enMouvement ? indexEtape : 0;

        for (int i = debut; i < chemin.length; i++) {
            if (carte.est(chemin[i])) {
                return true;
            }
        }
        return false;
    }


    private void lancerObstaclesAuto() {

        arreterObstaclesAuto();

        timerObstacles = new Timer(periodeObstaclesMs, e -> evenementObstacle());
        timerObstacles.start();
    }

    private void arreterObstaclesAuto() {
        if (timerObstacles != null) {
            timerObstacles.stop();
        }
    }


    private void evenementObstacle() {

        if (!enMouvement && !attenteChemin) {
            arreterObstaclesAuto();
            return;
        }

        int nombreChangements = 1 + hasard.nextInt(m / 20);

        int[] retires = new int[nombreChangements + 1];
        int nombreRetires = 0;
        int nombreAjoutes = 0;
        boolean gainPossible = false;

        for (int k = 0; k < nombreChangements; k++) {

            int retire = retirerObstacleAleatoire();
            if (retire >= 0) {
                retires[nombreRetires++] = retire;
                gainPossible |= peutRaccourcir(retire);
            }

            if (ajouterObstacleAleatoire(retires, nombreRetires) >= 0) {
                nombreAjoutes++;
            }
        }

        if (carte.nombre() > nombreObstaclesCible) {
            int enPlus = retirerObstacleAleatoire();
            if (enPlus >= 0) {
                nombreRetires++;
                gainPossible |= peutRaccourcir(enPlus);
            }
        }

        if (nombreAjoutes == 0 && nombreRetires == 0) {
            return;
        }

        apresChangement(
                nombreAjoutes > 0,
                gainPossible,
                "Obstacles : +" + nombreAjoutes + " / -" + nombreRetires
        );
    }

    private int retirerObstacleAleatoire() {

        if (carte.nombre() == 0) {
            return -1;
        }

        int n = m * m;

        for (int essai = 0; essai < 500; essai++) {
            int i = hasard.nextInt(n);
            if (carte.est(i)) {
                carte.retirer(i);
                return i;
            }
        }

        int debut = hasard.nextInt(n);
        for (int k = 0; k < n; k++) {
            int i = (debut + k) % n;
            if (carte.est(i)) {
                carte.retirer(i);
                return i;
            }
        }
        return -1;
    }

    private int ajouterObstacleAleatoire(int[] interdits, int nombreInterdits) {

        int cible = -1;

        if (chemin != null && hasard.nextInt(100) < 60) {

            int premier = indexEtape + 1;
            int dernier = chemin.length - 2;

            if (dernier >= premier) {
                for (int essai = 0; essai < 20 && cible < 0; essai++) {
                    int i = chemin[premier + hasard.nextInt(dernier - premier + 1)];
                    if (!carte.est(i) && !contient(interdits, nombreInterdits, i)) {
                        cible = i;
                    }
                }
            }
        }

        for (int essai = 0; essai < 200 && cible < 0; essai++) {
            int i = hasard.nextInt(m * m);
            if (i != posRobot && i != but && !carte.est(i) && !contient(interdits, nombreInterdits, i)) {
                cible = i;
            }
        }

        if (cible >= 0) {
            carte.poser(cible);
        }
        return cible;
    }

    private boolean contient(int[] tableau, int taille, int valeur) {
        for (int i = 0; i < taille; i++) {
            if (tableau[i] == valeur) {
                return true;
            }
        }
        return false;
    }


    private void appliquer(Planificateur.Resultat r) {
        chemin = r.chemin;
        cheminOptimal = r.chemin != null
                && r.algorithme != Planificateur.Algorithme.A_ETOILE_PONDERE
                && r.algorithme != Planificateur.Algorithme.REPARATION_LOCALE;
        indexEtape = 0;
        idAffichage = r.idRecherche;
        repaint();
    }


    public Planificateur.Resultat trouverChemin() {

        attenteChemin = false;

        Planificateur.Resultat r = planif.planifier(
                posRobot, but, null, 0, Planificateur.Evenement.INITIAL, true
        );

        appliquer(r);
        majStats();
        return r;
    }


    // AJOUT : compare le chemin affiché avec BFS (référence), A* et A* pondéré
    public String comparer() {

        if (chemin == null) {
            return "Cliquez d'abord sur « Trouver le chemin ».";
        }

        int longueurAffichee = chemin.length - 1 - indexEtape;

        Planificateur.Resultat bfs =
                planif.executer(posRobot, but, Planificateur.Algorithme.BFS);
        Planificateur.Resultat aEtoile =
                planif.executer(posRobot, but, Planificateur.Algorithme.A_ETOILE);

        Planificateur.Resultat pondere =
                planif.executer(posRobot, but, Planificateur.Algorithme.A_ETOILE_PONDERE);

        idAffichage = 0;
        repaint();

        if (bfs.chemin == null) {
            return "Aucun chemin vers la destination.";
        }

        String verdict = (longueurAffichee == bfs.longueur)
                ? "✔ Le chemin affiché est un plus court chemin."
                : "✘ Le chemin affiché n'est pas optimal.";

        return String.format(
                "<html>Chemin affiché : %d déplacements<br>"
                + "BFS : %d déplacements, %d cases explorées<br>"
                + "A* : %d déplacements, %d cases explorées<br>"
                + "A* pondéré : %d déplacements, %d cases explorées<br><br>"
                + "<b>%s</b></html>",
                longueurAffichee,
                bfs.longueur, bfs.casesExplorees,
                aEtoile.longueur, aEtoile.casesExplorees,
                pondere.longueur, pondere.casesExplorees,
                verdict);
    }


    private void replanifier(String evenement) {

        String debutMessage = (evenement == null) ? "" : evenement + " → ";
        boolean etaitEnMouvement = enMouvement || attenteChemin;

        Planificateur.Evenement type;
        if (attenteChemin || chemin == null) {
            type = Planificateur.Evenement.INITIAL;
        } else if (cheminBloque()) {
            type = Planificateur.Evenement.BLOCAGE;
        } else {
            type = Planificateur.Evenement.DISPARITION;
        }

        boolean optimalExige = (niveau != 2);

        Planificateur.Resultat r = planif.planifier(
                posRobot, but, chemin, indexEtape, type, optimalExige
        );
        majStats();

        if (r.chemin == null && r.tempsDepasse && chemin != null && !cheminBloque()) {
            cheminOptimal = false;
            idAffichage = r.idRecherche;
            notifier(debutMessage + "temps de calcul dépassé, itinéraire actuel conservé");
            repaint();
            return;
        }

        appliquer(r);

        if (r.chemin == null) {

            if (timerDeplacement != null) {
                timerDeplacement.stop();
            }
            enMouvement = false;
            attenteChemin = etaitEnMouvement;

            notifier(debutMessage + (etaitEnMouvement
                    ? "robot bloqué, en attente d'un chemin..."
                    : r.resumeCourt()));

        } else {

            if (attenteChemin) {
                attenteChemin = false;
                enMouvement = true;
                lancerTimer();
            }

            notifier(debutMessage + r.detail());
        }
    }

    private void notifier(String message) {
        if (ecouteurStatut != null) {
            ecouteurStatut.accept(message);
        }
    }

    private void majStats() {

        if (ecouteurStats == null) {
            return;
        }

        double moyenne = planif.moyenneMs();
        double limite = planif.limiteMs();

        String verdict = planif.nombreCalculs() == 0
                ? "—"
                : (moyenne <= limite ? "✔ respectée" : "✘ dépassée");

        ecouteurStats.accept(String.format(
                "Grille %d×%d | Temps moyen : %.3f ms / limite T(m) = %.1f ms %s | %d calculs | mémoire ≈ %d Ko",
                m, m, moyenne, limite, verdict, planif.nombreCalculs(), planif.memoireKo()
        ));
    }

    public boolean isEnMouvement() {
        return enMouvement;
    }


    public boolean demarrer() {

        if (enMouvement) {
            return true;
        }
        if (chemin == null || chemin.length < 2) {
            return false;
        }

        indexEtape = 0;
        enMouvement = true;
        lancerTimer();

        if (niveau >= 2) {
            lancerObstaclesAuto();
        }
        return true;
    }

    private void lancerTimer() {

        if (timerDeplacement != null) {
            timerDeplacement.stop();
        }

        timerDeplacement = new Timer(delaiPasMs, e -> {

            if (chemin == null) {
                timerDeplacement.stop();
                return;
            }

            if (indexEtape >= chemin.length - 1) {
                timerDeplacement.stop();
                arreterObstaclesAuto();
                enMouvement = false;
                chemin = null;
                repaint();
                notifier("Destination atteinte !");
                return;
            }

            indexEtape = Math.min(chemin.length - 1, indexEtape + Math.max(1, m / 60));
            posRobot = chemin[indexEtape];
            repaint();
        });

        timerDeplacement.start();
    }

    public void arreter() {
        if (timerDeplacement != null) {
            timerDeplacement.stop();
        }
        arreterObstaclesAuto();
        enMouvement = false;
        attenteChemin = false;
    }

    public void reinitialiser() {

        arreter();

        posRobot = depart;
        if (but == depart) {
            but = m * m - 1;
        }
        chemin = null;
        indexEtape = 0;

        planif.reinitialiserStats();
        genererObstacles();
        majStats();
        repaint();
    }


    @Override
    protected void paintComponent(Graphics g) {

        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g.create();

        g2.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON
        );

        tailleCellule = Math.min(getWidth(), getHeight()) / (double) m;

        if (tailleCellule <= 0) {
            g2.dispose();
            return;
        }

        int cote = (int) (tailleCellule * m);
        debutX = (getWidth() - cote) / 2;
        debutY = (getHeight() - cote) / 2;

        dessinerCellules(g2, cote);

        if (tailleCellule >= 8) {
            dessinerLignes(g2);
        }

        dessinerDestination(g2);
        dessinerChemin(g2);
        dessinerRobot(g2);

        g2.dispose();
    }


    private void dessinerCellules(Graphics2D g2, int cote) {

        if (image == null) {
            image = new BufferedImage(m, m, BufferedImage.TYPE_INT_RGB);
        }

        for (int i = 0; i < m * m; i++) {
            Color couleur = Color.WHITE;
            if (carte.est(i)) {
                couleur = couleurObstacle;
            } else if (idAffichage > 0 && planif.estAtteinte(i, idAffichage)) {
                couleur = couleurExploree;
            }
            image.setRGB(i % m, i / m, couleur.getRGB());
        }

        g2.drawImage(image, debutX, debutY, cote, cote, null);
    }

    private void dessinerLignes(Graphics2D g2) {

        g2.setColor(couleurGrille);
        int cote = (int) (m * tailleCellule);

        for (int i = 0; i <= m; i++) {
            int y = debutY + (int) (i * tailleCellule);
            g2.drawLine(debutX, y, debutX + cote, y);

            int x = debutX + (int) (i * tailleCellule);
            g2.drawLine(x, debutY, x, debutY + cote);
        }
    }

    private int centreX(int index) {
        return debutX + (int) ((index % m + 0.5) * tailleCellule);
    }

    private int centreY(int index) {
        return debutY + (int) ((index / m + 0.5) * tailleCellule);
    }


    private void dessinerChemin(Graphics2D g2) {

        if (chemin == null || chemin.length < 2) {
            return;
        }

        g2.setColor(couleurChemin);
        g2.setStroke(new BasicStroke(
                (float) Math.max(2, tailleCellule / 3),
                BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND
        ));

        int debut = enMouvement ? indexEtape : 0;

        for (int i = debut; i < chemin.length - 1; i++) {
            g2.drawLine(centreX(chemin[i]), centreY(chemin[i]),
                    centreX(chemin[i + 1]), centreY(chemin[i + 1]));
        }

        g2.setStroke(new BasicStroke(1f));
    }


    private void dessinerRobot(Graphics2D g2) {

        int d = (int) Math.max(8, tailleCellule * 0.8);

        g2.setColor(couleurRobot);
        g2.fillOval(centreX(posRobot) - d / 2, centreY(posRobot) - d / 2, d, d);
    }

    private void dessinerDestination(Graphics2D g2) {

        int d = (int) Math.max(8, tailleCellule * 0.8);

        g2.setColor(couleurDestination);
        g2.fillRect(centreX(but) - d / 2, centreY(but) - d / 2, d, d);
    }
}