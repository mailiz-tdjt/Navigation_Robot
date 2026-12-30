  package navigation_robot;

import javax.swing.*;
import java.awt.*;

public class Navigation_Robot {

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            JFrame fenetre = new JFrame("ROBOT NAVIGATION ");

            fenetre.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            fenetre.setSize(1000, 880);
            fenetre.setMinimumSize(new Dimension(1000, 780));
            fenetre.setLocationRelativeTo(null);

            afficherMenu(fenetre);

            fenetre.setVisible(true);
        });
    }

    private static void afficherMenu(JFrame fenetre) {
        fenetre.setContentPane(creerMenu(fenetre));
        fenetre.revalidate();
        fenetre.repaint();
    }

    private static void afficherNiveau(JFrame fenetre, int niveau) {
        fenetre.setContentPane(new PanneauNiveau(niveau, () -> afficherMenu(fenetre)));
        fenetre.revalidate();
        fenetre.repaint();
    }

    private static JPanel creerMenu(JFrame fenetre) {

        JPanel menu = new JPanel(new BorderLayout(0, 30));
        menu.setBackground(new Color(240, 245, 252));
        menu.setBorder(BorderFactory.createEmptyBorder(40, 40, 30, 40));

        JLabel titre = new JLabel("Navigation intelligente du robot", SwingConstants.CENTER);
        titre.setFont(new Font("Segoe UI", Font.BOLD, 28));
        titre.setForeground(new Color(30, 50, 80));

        JLabel sousTitre = new JLabel("", SwingConstants.CENTER);
        sousTitre.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        sousTitre.setForeground(new Color(100, 115, 135));

        JPanel entete = new JPanel();
        entete.setLayout(new BoxLayout(entete, BoxLayout.Y_AXIS));
        entete.setOpaque(false);
        titre.setAlignmentX(Component.CENTER_ALIGNMENT);
        sousTitre.setAlignmentX(Component.CENTER_ALIGNMENT);
        entete.add(titre);
        entete.add(Box.createVerticalStrut(8));
        entete.add(sousTitre);

        JPanel cartes = new JPanel(new GridLayout(1, 3, 20, 0));
        cartes.setOpaque(false);

        cartes.add(creerCarte(
                1, "Facile", "Recherche d'un chemin",
                "Le robot trouve un chemin valide vers la destination dans un environnement avec des obstacles fixes.",
                new Color(22, 163, 74),
                () -> afficherNiveau(fenetre, 1)
        ));

        cartes.add(creerCarte(
                2, "Moyen", "Obstacles en temps réel",
                "Des obstacles apparaissent ou disparaissent pendant le déplacement. Le chemin est réparé ou recalculé.",
                new Color(217, 119, 6),
                () -> afficherNiveau(fenetre, 2)
        ));

        cartes.add(creerCarte(
                3, "Difficile", "Plus court chemin",
                "Plus court chemin avec A*, recalculé en temps borné T(m) quand les obstacles changent.",
                new Color(124, 58, 237),
                () -> afficherNiveau(fenetre, 3)
        ));

        JPanel centre = new JPanel(new GridBagLayout());
        centre.setOpaque(false);
        centre.add(cartes, new GridBagConstraints(
                0, 0, 1, 1, 1.0, 0.0,
                GridBagConstraints.CENTER, GridBagConstraints.HORIZONTAL,
                new Insets(0, 0, 0, 0), 0, 0
        ));

        menu.add(entete, BorderLayout.NORTH);
        menu.add(centre, BorderLayout.CENTER);

        return menu;
    }

    private static JPanel creerCarte(
            int numero,
            String difficulte,
            String nom,
            String description,
            Color couleur,
            Runnable action
    ) {

        JPanel carte = new JPanel(new BorderLayout(0, 15));
        carte.setBackground(Color.WHITE);
        carte.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(220, 228, 238)),
                BorderFactory.createEmptyBorder(25, 20, 25, 20)
        ));

        JLabel labelNumero = new JLabel(String.valueOf(numero), SwingConstants.CENTER);
        labelNumero.setFont(new Font("Segoe UI", Font.BOLD, 56));
        labelNumero.setForeground(couleur);
        labelNumero.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel labelDifficulte = new JLabel("Niveau " + numero + " — " + difficulte, SwingConstants.CENTER);
        labelDifficulte.setFont(new Font("Segoe UI", Font.BOLD, 16));
        labelDifficulte.setForeground(new Color(30, 50, 80));
        labelDifficulte.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel labelNom = new JLabel(nom, SwingConstants.CENTER);
        labelNom.setFont(new Font("Segoe UI", Font.BOLD, 13));
        labelNom.setForeground(couleur);
        labelNom.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel labelDescription = new JLabel(
                "<html><div style='text-align:center; width:190px'>" + description + "</div></html>",
                SwingConstants.CENTER
        );
        labelDescription.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        labelDescription.setForeground(new Color(100, 115, 135));
        labelDescription.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel contenu = new JPanel();
        contenu.setLayout(new BoxLayout(contenu, BoxLayout.Y_AXIS));
        contenu.setOpaque(false);
        contenu.add(labelNumero);
        contenu.add(Box.createVerticalStrut(10));
        contenu.add(labelDifficulte);
        contenu.add(Box.createVerticalStrut(4));
        contenu.add(labelNom);
        contenu.add(Box.createVerticalStrut(15));
        contenu.add(labelDescription);

        JButton bouton = PanneauNiveau.creerBouton("Commencer", couleur);
        bouton.addActionListener(e -> action.run());

        JPanel bas = new JPanel(new FlowLayout(FlowLayout.CENTER));
        bas.setOpaque(false);
        bas.add(bouton);

        carte.add(contenu, BorderLayout.CENTER);
        carte.add(bas, BorderLayout.SOUTH);

        return carte;
    }
}