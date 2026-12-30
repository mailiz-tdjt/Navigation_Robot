package navigation_robot;

import javax.swing.*;
import java.awt.*;


public class PanneauNiveau extends JPanel {

    public PanneauNiveau(int niveau, Runnable retourMenu) {

        setLayout(new BorderLayout(12, 12));
        setBackground(new Color(240, 245, 252));
        setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));

        String[] difficultes = {"Facile", "Moyen", "Difficile"};
        String[] sousTitres = {
                "Chemin valide avec obstacles fixes — l'algorithme (BFS ou A*) est choisi selon la situation",
                "Obstacles dynamiques — réparation locale du chemin, repli sur une recherche complète",
                "Plus court chemin avec A* sous contrainte de temps T(m) — sélection dynamique de l'algorithme"
        };
        String[] consignes = {
                "Obstacles générés automatiquement. Cliquez sur « Trouver le chemin ».",
                "Des obstacles apparaissent et disparaissent pendant le déplacement (vous pouvez aussi cliquer).",
                "A* : chemin optimal recalculé à chaque changement utile. Obstacles automatiques + clics."
        };
        Color[] couleurs = {
                new Color(22, 163, 74),
                new Color(217, 119, 6),
                new Color(124, 58, 237)
        };

        Color couleurNiveau = couleurs[niveau - 1];

        JLabel titre = new JLabel("Niveau " + niveau + " — " + difficultes[niveau - 1]);
        titre.setFont(new Font("Segoe UI", Font.BOLD, 22));
        titre.setForeground(couleurNiveau);

        JLabel sousTitre = new JLabel(sousTitres[niveau - 1]);
        sousTitre.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        sousTitre.setForeground(new Color(100, 115, 135));

        JPanel textesTitre = new JPanel();
        textesTitre.setLayout(new BoxLayout(textesTitre, BoxLayout.Y_AXIS));
        textesTitre.setOpaque(false);
        textesTitre.add(titre);
        textesTitre.add(Box.createVerticalStrut(4));
        textesTitre.add(sousTitre);

        JLabel statut = new JLabel(consignes[niveau - 1]);
        statut.setForeground(new Color(30, 50, 80));
        statut.setFont(new Font("Segoe UI", Font.PLAIN, 12));

        JLabel stats = new JLabel(" ");
        stats.setForeground(new Color(100, 115, 135));
        stats.setFont(new Font("Segoe UI", Font.BOLD, 12));

        GrilleRobot grille = new GrilleRobot(
                niveau,
                texte -> statut.setText(texte),
                texte -> stats.setText(texte)
        );

        JPanel panneauInfo = new JPanel(new GridLayout(3, 1));
        panneauInfo.setBackground(Color.WHITE);
        panneauInfo.setBorder(BorderFactory.createLineBorder(new Color(220, 228, 238)));

        JPanel ligneLegende = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 4));
        ligneLegende.setOpaque(false);
        ligneLegende.add(creerLegende("● Robot", new Color(37, 99, 235)));
        ligneLegende.add(creerLegende("■ Destination", new Color(22, 163, 74)));
        ligneLegende.add(creerLegende("■ Obstacle", new Color(70, 80, 100)));
        ligneLegende.add(creerLegende("▬ Chemin", new Color(245, 158, 11)));
        ligneLegende.add(creerLegende("■ Cases explorées", new Color(120, 160, 220)));

        JPanel ligneStatut = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 4));
        ligneStatut.setOpaque(false);
        ligneStatut.add(statut);

        JPanel ligneStats = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 4));
        ligneStats.setOpaque(false);
        ligneStats.add(stats);

        panneauInfo.add(ligneLegende);
        panneauInfo.add(ligneStatut);
        panneauInfo.add(ligneStats);

        JPanel panneauCentre = new JPanel(new BorderLayout(0, 8));
        panneauCentre.setOpaque(false);
        panneauCentre.add(grille, BorderLayout.CENTER);
        panneauCentre.add(panneauInfo, BorderLayout.SOUTH);

        JButton boutonChemin = creerBouton("Trouver le chemin", new Color(37, 99, 235));
        JButton boutonDemarrer = creerBouton("Démarrer", new Color(22, 163, 74));
        JButton boutonReset = creerBouton("Réinitialiser", new Color(100, 116, 139));
        JButton boutonMenu = creerBouton("← Menu", new Color(71, 85, 105));

        boutonChemin.addActionListener(e -> {
            if (grille.isEnMouvement()) {
                return;
            }
            statut.setText(grille.trouverChemin().detail());
        });

        boutonDemarrer.addActionListener(e -> {
            if (!grille.demarrer()) {
                JOptionPane.showMessageDialog(
                        this,
                        "Cliquez d'abord sur « Trouver le chemin ».",
                        "Déplacement du robot",
                        JOptionPane.INFORMATION_MESSAGE
                );
            } else {
                statut.setText("Le robot se déplace vers la destination...");
            }
        });

        boutonReset.addActionListener(e -> {
            grille.reinitialiser();
            statut.setText("Nouveaux obstacles générés automatiquement.");
        });

        boutonMenu.addActionListener(e -> {
            grille.arreter();
            retourMenu.run();
        });

        JPanel ligneBoutons = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 4));
        ligneBoutons.setOpaque(false);
        ligneBoutons.add(boutonChemin);
        ligneBoutons.add(boutonDemarrer);
        ligneBoutons.add(boutonReset);

        if (niveau == 3) {
            JButton boutonComparer = creerBouton("Comparer", new Color(124, 58, 237));
            boutonComparer.addActionListener(e -> {
                if (!grille.isEnMouvement()) {
                    JOptionPane.showMessageDialog(this, grille.comparer(),
                            "Comparaison", JOptionPane.INFORMATION_MESSAGE);
                }
            });
            ligneBoutons.add(boutonComparer);
        }

        JComboBox<Integer> choixTaille = new JComboBox<>(new Integer[]{60, 120, 250, 500, 1000});
        choixTaille.addActionListener(e -> {
            int taille = (Integer) choixTaille.getSelectedItem();
            grille.changerTaille(taille);
            statut.setText("Nouvelle grille " + taille + " × " + taille + ".");
        });
        ligneBoutons.add(new JLabel("Taille :"));
        ligneBoutons.add(choixTaille);

        ligneBoutons.add(boutonMenu);

        add(textesTitre, BorderLayout.NORTH);
        add(panneauCentre, BorderLayout.CENTER);
        add(ligneBoutons, BorderLayout.SOUTH);
    }

    private static JLabel creerLegende(String texte, Color couleur) {
        JLabel label = new JLabel(texte);
        label.setForeground(couleur);
        label.setFont(new Font("Segoe UI", Font.BOLD, 12));
        return label;
    }

    static JButton creerBouton(String texte, Color couleur) {

        JButton bouton = new JButton(texte);

        bouton.setFont(new Font("Segoe UI", Font.BOLD, 13));
        bouton.setForeground(Color.WHITE);
        bouton.setBackground(couleur);

        bouton.setFocusPainted(false);
        bouton.setBorderPainted(false);
        bouton.setOpaque(true);

        bouton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        bouton.setPreferredSize(new Dimension(145, 42));

        return bouton;
    }
}