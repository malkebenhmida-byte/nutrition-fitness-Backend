package com.example.appsuivienutritionnelfitness;

import com.example.appsuivienutritionnelfitness.Entity.Exercice;
import com.example.appsuivienutritionnelfitness.Repository.ExerciceRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Pré-charge les 20 exercices dans la base de données au démarrage.
 * US30 — Partie sport — Balloumi Safa
 */
@Component
public class ExerciceSeeder implements CommandLineRunner {

    private final ExerciceRepository repo;

    public ExerciceSeeder(ExerciceRepository repo) {
        this.repo = repo;
    }

    @Override
    public void run(String... args) {
        if (repo.count() > 0)
            return; // already seeded

        List<Exercice> exercices = List.of(
                build("Squat", "debutant",
                        "Exercice de renforcement musculaire qui développe les jambes et les fessiers.",
                        "Quadriceps, fessiers et ischio-jambiers",
                        "Debout, pieds écartés à la largeur des épaules, dos droit.",
                        "1. Plier les genoux et pousser les hanches vers l'arrière.\n2. Descendre progressivement en gardant le dos droit.\n3. Pousser sur les pieds pour revenir debout.",
                        3, 12, null, 60, 5, "moderee", "squat.jpg"),

                build("Fentes avant", "debutant",
                        "Exercice qui renforce les jambes et améliore l'équilibre.",
                        "Quadriceps, fessiers et ischio-jambiers",
                        "Debout, pieds parallèles et mains sur les hanches.",
                        "1. Faire un pas vers l'avant.\n2. Plier les deux genoux progressivement.\n3. Revenir à la position initiale et changer de jambe.",
                        3, 10, null, 60, 6, "moderee", "fentes_avant.jpg"),

                build("Glute Bridge", "debutant",
                        "Exercice destiné au renforcement des fessiers et à la stabilité du bassin.",
                        "Fessiers, ischio-jambiers et abdominaux",
                        "Allongé sur le dos, genoux pliés et pieds au sol.",
                        "1. Contracter les fessiers.\n2. Soulever les hanches jusqu'à aligner le bassin et le tronc.\n3. Redescendre lentement.",
                        3, 15, null, 45, 5, "faible", "glute_bridge.jpg"),

                build("Calf Raises", "debutant",
                        "Exercice qui renforce les muscles des mollets.",
                        "Gastrocnémien et soléaire",
                        "Debout, pieds parallèles.",
                        "1. Monter progressivement sur la pointe des pieds.\n2. Maintenir brièvement la position.\n3. Redescendre lentement.",
                        3, 15, null, 45, 4, "faible", "calf_raises.jpg"),

                build("Wall Sit", "debutant",
                        "Exercice statique qui développe l'endurance musculaire des jambes.",
                        "Quadriceps, fessiers et mollets",
                        "Dos contre un mur, pieds légèrement avancés.",
                        "1. Glisser le dos le long du mur.\n2. Plier les genoux dans une position confortable.\n3. Maintenir la position puis remonter lentement.",
                        3, null, 30, 60, 5, "moderee", "wall_sit.jpg"),

                build("Push-ups", "intermediaire",
                        "Exercice au poids du corps qui renforce le haut du corps.",
                        "Pectoraux, triceps et épaules",
                        "Position de planche, mains au sol légèrement plus larges que les épaules.",
                        "1. Garder le corps aligné.\n2. Plier les coudes pour descendre la poitrine.\n3. Repousser le sol pour revenir à la position initiale.",
                        3, 10, null, 60, 5, "moderee", "pushups.jpg"),

                build("Biceps Curls", "debutant",
                        "Exercice avec haltères qui développe la force des bras.",
                        "Biceps et brachial",
                        "Debout, un haltère dans chaque main, bras le long du corps.",
                        "1. Garder les coudes près du corps.\n2. Plier les bras pour remonter les haltères.\n3. Redescendre lentement.",
                        3, 12, null, 60, 5, "moderee", "biceps_curls.jpg"),

                build("Shoulder Press", "intermediaire",
                        "Exercice qui renforce les épaules et les bras.",
                        "Deltoïdes et triceps",
                        "Debout ou assis, haltères à hauteur des épaules.",
                        "1. Stabiliser le dos et le tronc.\n2. Pousser les haltères vers le haut.\n3. Redescendre progressivement à hauteur des épaules.",
                        3, 10, null, 60, 5, "moderee", "shoulder_press.jpg"),

                build("Bent-Over Row", "intermediaire",
                        "Exercice de traction qui développe les muscles du dos.",
                        "Grand dorsal, trapèzes et biceps",
                        "Debout, genoux légèrement fléchis, buste incliné et dos droit.",
                        "1. Tenir les haltères avec les bras tendus.\n2. Tirer les haltères vers le ventre.\n3. Redescendre lentement.",
                        3, 12, null, 60, 5, "moderee", "bent_over_row.jpg"),

                build("Triceps Dips", "intermediaire",
                        "Exercice qui renforce principalement l'arrière des bras.",
                        "Triceps et deltoïdes antérieurs",
                        "Mains posées sur un banc stable, pieds au sol.",
                        "1. Garder le dos proche du banc.\n2. Plier légèrement les coudes pour descendre.\n3. Pousser sur les mains pour remonter.",
                        3, 10, null, 60, 5, "moderee", "triceps_dips.jpg"),

                build("Plank", "debutant",
                        "Exercice statique qui améliore la stabilité du tronc.",
                        "Abdominaux, transverse et épaules",
                        "Avant-bras au sol, jambes tendues et corps aligné.",
                        "1. Placer les coudes sous les épaules.\n2. Contracter les abdominaux.\n3. Maintenir le corps aligné.",
                        3, null, 30, 45, 4, "moderee", "plank.jpg"),

                build("Bicycle Crunch", "intermediaire",
                        "Exercice abdominal qui sollicite les muscles du ventre et les obliques.",
                        "Grand droit et obliques",
                        "Allongé sur le dos, genoux fléchis et mains derrière la tête.",
                        "1. Soulever légèrement les épaules.\n2. Ramener le coude vers le genou opposé.\n3. Alterner les côtés avec un mouvement contrôlé.",
                        3, 20, null, 45, 5, "moderee", "bicycle_crunch.jpg"),

                build("Leg Raises", "intermediaire",
                        "Exercice qui renforce les muscles abdominaux et stabilisateurs.",
                        "Abdominaux et fléchisseurs de la hanche",
                        "Allongé sur le dos, jambes tendues.",
                        "1. Garder le dos dans une position confortable.\n2. Lever progressivement les jambes.\n3. Les redescendre lentement sans forcer.",
                        3, 12, null, 45, 5, "moderee", "leg_raises.jpg"),

                build("Dead Bug", "debutant",
                        "Exercice qui améliore la stabilité abdominale et la coordination.",
                        "Transverse, abdominaux et muscles stabilisateurs",
                        "Allongé sur le dos, bras levés et genoux pliés à 90 degrés.",
                        "1. Tendre un bras vers l'arrière.\n2. Tendre simultanément la jambe opposée.\n3. Revenir au centre et alterner.",
                        3, 10, null, 45, 5, "faible", "dead_bug.jpg"),

                build("Mountain Climbers", "intermediaire",
                        "Exercice dynamique combinant renforcement abdominal et activité cardiovasculaire.",
                        "Abdominaux, épaules et fléchisseurs de la hanche",
                        "Position de planche, bras tendus.",
                        "1. Garder les mains sous les épaules.\n2. Ramener un genou vers la poitrine.\n3. Alterner les jambes avec un rythme contrôlé.",
                        3, null, 30, 45, 5, "elevee", "mountain_climbers.jpg"),

                build("Jumping Jacks", "debutant",
                        "Exercice cardiovasculaire qui mobilise tout le corps.",
                        "Jambes, épaules et muscles stabilisateurs",
                        "Debout, pieds rapprochés et bras le long du corps.",
                        "1. Sauter en écartant les jambes.\n2. Lever les bras au-dessus de la tête.\n3. Revenir à la position initiale.",
                        3, null, 30, 30, 4, "moderee", "jumping_jacks.jpg"),

                build("Burpees", "avance",
                        "Exercice complet qui combine renforcement musculaire et cardio.",
                        "Jambes, pectoraux, épaules et abdominaux",
                        "Debout, pieds écartés à la largeur des hanches.",
                        "1. Descendre en position accroupie.\n2. Placer les mains au sol et envoyer les pieds vers l'arrière.\n3. Ramener les pieds et revenir debout sans saut obligatoire.",
                        3, 8, null, 90, 6, "elevee", "burpees.jpg"),

                build("High Knees", "intermediaire",
                        "Exercice cardiovasculaire qui développe la coordination et l'endurance.",
                        "Quadriceps, mollets et abdominaux",
                        "Debout, pieds écartés à la largeur des hanches.",
                        "1. Lever alternativement les genoux.\n2. Garder le buste droit.\n3. Continuer avec un rythme adapté.",
                        3, null, 30, 45, 5, "elevee", "high_knees.jpg"),

                build("Butt Kicks", "debutant",
                        "Exercice dynamique qui active les muscles des jambes et améliore la coordination.",
                        "Ischio-jambiers et mollets",
                        "Debout, dos droit et bras légèrement fléchis.",
                        "1. Lever un talon vers les fessiers.\n2. Reposer le pied et alterner.\n3. Maintenir un rythme régulier.",
                        3, null, 30, 30, 4, "moderee", "butt_kicks.jpg"),

                build("Skater Jumps", "avance",
                        "Exercice dynamique qui améliore l'équilibre et la coordination latérale.",
                        "Quadriceps, fessiers, mollets et muscles stabilisateurs",
                        "Debout, genoux légèrement fléchis.",
                        "1. Faire un déplacement latéral contrôlé.\n2. Réceptionner le poids du corps sur une jambe.\n3. Alterner de l'autre côté.",
                        3, 10, null, 60, 5, "elevee", "skater_jumps.jpg"));

        repo.saveAll(exercices);
        System.out.println("✅ 20 exercices chargés dans la base de données.");
    }

    private Exercice build(String nom, String niveau, String description,
            String muscles, String position, String etapes,
            Integer series, Integer reps, Integer dureeSec,
            Integer repos, Integer dureeMin, String intensite,
            String photo) {
        Exercice e = new Exercice();
        e.setNom(nom);
        e.setNiveau(niveau);
        e.setDescription(description);
        e.setMusclesCibles(muscles);
        e.setPositionDepart(position);
        e.setEtapes(etapes);
        e.setSeries(series);
        e.setRepetitions(reps);
        e.setDureeSecondes(dureeSec);
        e.setReposSecondes(repos);
        e.setDureeEstimeeMinutes(dureeMin);
        e.setIntensite(intensite);
        e.setPhoto(photo);
        return e;
    }
}
