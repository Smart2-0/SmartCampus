package com.smartcampus.service;

import com.smartcampus.config.ConfigurationPlanning;
import com.smartcampus.config.ConfigurationPlanning.Creneau;
import com.smartcampus.dto.ConfigurationPlanningResponse;
import com.smartcampus.dto.ConfigurationPlanningResponse.CreneauResponse;
import com.smartcampus.dto.GenerationEmploiDuTempsResponse;
import com.smartcampus.dto.ModuleNonPlanifie;
import com.smartcampus.dto.SeanceRequest;
import com.smartcampus.dto.SeanceResponse;
import com.smartcampus.entity.Enseignant;
import com.smartcampus.entity.JourSemaine;
import com.smartcampus.entity.Module;
import com.smartcampus.entity.Seance;
import com.smartcampus.entity.Semestre;
import com.smartcampus.entity.TypeSeance;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.repository.ModuleRepository;
import com.smartcampus.repository.SeanceRepository;
import com.smartcampus.repository.SemestreRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Gestion des seances et generation automatique de l'emploi du temps d'un semestre (SMAR-14 / US-09).
 *
 * <p>Deux seances sont en conflit si elles se chevauchent le meme jour, pendant la meme periode
 * (meme annee universitaire et meme parite de semestre : S1, S3, S5... au premier semestre de l'annee,
 * S2, S4, S6... au second), et partagent la salle, l'enseignant ou le semestre (meme groupe d'etudiants).
 *
 * <p>L'algorithme glouton parcourt les modules du semestre par code. Pour chacun, il essaie les jours
 * les moins charges pour ce semestre, puis les creneaux et les salles predefinis, et retient le premier
 * placement sans conflit.
 */
@Service
@Transactional
public class PlanificationService {

    private static final Pattern NUMERO_SEMESTRE = Pattern.compile("(\\d{1,9})");
    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm");
    static final Comparator<Seance> ORDRE_SEANCES = Comparator
            .comparing(Seance::getJour)
            .thenComparing(Seance::getHeureDebut)
            .thenComparing(seance -> seance.getModule().getCode());

    private final SeanceRepository seanceRepository;
    private final ModuleRepository moduleRepository;
    private final SemestreRepository semestreRepository;
    private final ConfigurationPlanning configuration;

    public PlanificationService(SeanceRepository seanceRepository,
                                ModuleRepository moduleRepository,
                                SemestreRepository semestreRepository,
                                ConfigurationPlanning configuration) {
        this.seanceRepository = seanceRepository;
        this.moduleRepository = moduleRepository;
        this.semestreRepository = semestreRepository;
        this.configuration = configuration;
    }

    @Transactional(readOnly = true)
    public ConfigurationPlanningResponse configuration() {
        return new ConfigurationPlanningResponse(
                List.of(JourSemaine.values()),
                configuration.creneaux().stream()
                        .map(creneau -> new CreneauResponse(creneau.debut(), creneau.fin()))
                        .toList(),
                configuration.salles(),
                List.of(TypeSeance.values())
        );
    }

    @Transactional(readOnly = true)
    public List<SeanceResponse> seancesDuSemestre(Long semestreId) {
        findSemestre(semestreId);
        return seanceRepository.findBySemestreId(semestreId).stream()
                .sorted(ORDRE_SEANCES)
                .map(PlanificationService::toResponse)
                .toList();
    }

    /**
     * @param remplacer {@code true} supprime d'abord les seances existantes du semestre ;
     *                  sinon les modules deja planifies sont conserves tels quels.
     */
    public GenerationEmploiDuTempsResponse generer(Long semestreId, boolean remplacer) {
        Semestre semestre = findSemestre(semestreId);
        List<Seance> occupees = new ArrayList<>(
                seanceRepository.findByAnneeUniversitaire(semestre.getAnneeUniversitaire()));

        int supprimees = 0;
        if (remplacer) {
            List<Seance> duSemestre = occupees.stream().filter(seance -> estDuSemestre(seance, semestreId)).toList();
            seanceRepository.deleteAll(duSemestre);
            occupees.removeAll(duSemestre);
            supprimees = duSemestre.size();
        }

        Set<Long> dejaPlanifies = occupees.stream()
                .filter(seance -> estDuSemestre(seance, semestreId))
                .map(seance -> seance.getModule().getId())
                .collect(Collectors.toSet());

        List<Module> modules = moduleRepository.findBySemestreId(semestreId).stream()
                .sorted(Comparator.comparing(Module::getCode))
                .toList();
        List<Seance> creees = new ArrayList<>();
        List<ModuleNonPlanifie> nonPlanifies = new ArrayList<>();
        for (Module module : modules) {
            if (dejaPlanifies.contains(module.getId())) {
                continue;
            }
            if (!aUnEnseignantActif(module)) {
                nonPlanifies.add(new ModuleNonPlanifie(module.getId(), module.getCode(),
                        "Aucun enseignant actif n'est affecté à ce module"));
                continue;
            }
            Optional<Seance> placement = premierPlacementLibre(module, semestreId, occupees);
            if (placement.isEmpty()) {
                nonPlanifies.add(new ModuleNonPlanifie(module.getId(), module.getCode(),
                        "Aucun créneau libre sans conflit (salles, enseignant ou semestre déjà occupés)"));
                continue;
            }
            occupees.add(placement.get());
            creees.add(placement.get());
        }
        seanceRepository.saveAll(creees);

        List<SeanceResponse> emploiDuTemps = occupees.stream()
                .filter(seance -> estDuSemestre(seance, semestreId))
                .sorted(ORDRE_SEANCES)
                .map(PlanificationService::toResponse)
                .toList();
        return new GenerationEmploiDuTempsResponse(semestre.getId(), semestre.getCode(), creees.size(), supprimees,
                nonPlanifies, emploiDuTemps);
    }

    public SeanceResponse creer(SeanceRequest request) {
        Module module = findModule(request.moduleId());
        Seance seance = new Seance(request.jour(), request.heureDebut(), request.heureFin(),
                request.salle().trim(), request.typeSeance(), module);
        verifier(seance, request.enseignantId(), null);
        return toResponse(seanceRepository.save(seance));
    }

    public SeanceResponse modifier(Long id, SeanceRequest request) {
        Seance seance = findSeance(id);
        Module module = findModule(request.moduleId());
        Seance candidate = new Seance(request.jour(), request.heureDebut(), request.heureFin(),
                request.salle().trim(), request.typeSeance(), module);
        verifier(candidate, request.enseignantId(), id);

        seance.setJour(candidate.getJour());
        seance.setHeureDebut(candidate.getHeureDebut());
        seance.setHeureFin(candidate.getHeureFin());
        seance.setSalle(candidate.getSalle());
        seance.setTypeSeance(candidate.getTypeSeance());
        seance.setModule(module);
        return toResponse(seanceRepository.save(seance));
    }

    public void supprimer(Long id) {
        seanceRepository.delete(findSeance(id));
    }

    private void verifier(Seance candidate, Long enseignantIdDemande, Long seanceIgnoree) {
        if (!candidate.getHeureDebut().isBefore(candidate.getHeureFin())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "L'heure de début doit précéder l'heure de fin");
        }
        Module module = candidate.getModule();
        if (!aUnEnseignantActif(module)) {
            throw new ConflictException("Affectez d'abord un enseignant actif au module " + module.getCode()
                    + " avant de le planifier");
        }
        if (enseignantIdDemande != null && !enseignantIdDemande.equals(module.getEnseignant().getId())) {
            throw new ConflictException("L'enseignant indiqué n'est pas celui affecté au module " + module.getCode());
        }
        List<Seance> occupees = seanceRepository.findByAnneeUniversitaire(
                module.getSemestre().getAnneeUniversitaire());
        conflit(candidate, occupees, seanceIgnoree).ifPresent(raison -> {
            throw new ConflictException(raison);
        });
    }

    private Optional<Seance> premierPlacementLibre(Module module, Long semestreId, List<Seance> occupees) {
        List<JourSemaine> jours = Arrays.stream(JourSemaine.values())
                .sorted(Comparator.comparingLong((JourSemaine jour) -> charge(jour, semestreId, occupees))
                        .thenComparing(Enum::ordinal))
                .toList();
        for (JourSemaine jour : jours) {
            for (Creneau creneau : configuration.creneaux()) {
                for (String salle : configuration.salles()) {
                    Seance candidate = new Seance(jour, creneau.debut(), creneau.fin(), salle, TypeSeance.COURS, module);
                    if (conflit(candidate, occupees, null).isEmpty()) {
                        return Optional.of(candidate);
                    }
                }
            }
        }
        return Optional.empty();
    }

    private static long charge(JourSemaine jour, Long semestreId, List<Seance> occupees) {
        return occupees.stream()
                .filter(seance -> seance.getJour() == jour && estDuSemestre(seance, semestreId))
                .count();
    }

    /**
     * @return la raison du premier conflit trouve, ou vide si la seance peut etre placee.
     */
    static Optional<String> conflit(Seance candidate, List<Seance> occupees, Long seanceIgnoree) {
        Semestre semestre = candidate.getModule().getSemestre();
        Long enseignantId = enseignantId(candidate.getModule());
        for (Seance autre : occupees) {
            if (autre == candidate || (seanceIgnoree != null && seanceIgnoree.equals(autre.getId()))) {
                continue;
            }
            Semestre autreSemestre = autre.getModule().getSemestre();
            if (autre.getJour() != candidate.getJour()
                    || !chevauche(candidate, autre)
                    || !memePeriode(semestre, autreSemestre)) {
                continue;
            }
            String quand = autre.getJour() + " " + HEURE.format(autre.getHeureDebut()) + "–"
                    + HEURE.format(autre.getHeureFin()) + " (" + autre.getModule().getCode() + ")";
            if (autre.getSalle().equalsIgnoreCase(candidate.getSalle())) {
                return Optional.of("Conflit de salle : " + autre.getSalle() + " est déjà occupée le " + quand);
            }
            if (enseignantId != null && enseignantId.equals(enseignantId(autre.getModule()))) {
                Enseignant enseignant = candidate.getModule().getEnseignant();
                return Optional.of("Conflit d'enseignant : " + enseignant.getPrenom() + " " + enseignant.getNom()
                        + " a déjà cours le " + quand);
            }
            if (Objects.equals(semestre.getId(), autreSemestre.getId())) {
                return Optional.of("Conflit de semestre : " + semestre.getCode() + " ("
                        + semestre.getFiliere().getCode() + ") a déjà cours le " + quand);
            }
        }
        return Optional.empty();
    }

    private static boolean chevauche(Seance premiere, Seance seconde) {
        return premiere.getHeureDebut().isBefore(seconde.getHeureFin())
                && seconde.getHeureDebut().isBefore(premiere.getHeureFin());
    }

    /**
     * Meme annee universitaire et meme parite de semestre. Un code sans numero est considere
     * comme concurrent de tous les semestres de l'annee (choix prudent).
     */
    static boolean memePeriode(Semestre premier, Semestre second) {
        if (!premier.getAnneeUniversitaire().equals(second.getAnneeUniversitaire())) {
            return false;
        }
        Integer parite = parite(premier);
        Integer autreParite = parite(second);
        return parite == null || autreParite == null || parite.equals(autreParite);
    }

    private static Integer parite(Semestre semestre) {
        Matcher matcher = NUMERO_SEMESTRE.matcher(semestre.getCode());
        return matcher.find() ? Integer.parseInt(matcher.group(1)) % 2 : null;
    }

    private static boolean estDuSemestre(Seance seance, Long semestreId) {
        return seance.getModule().getSemestre().getId().equals(semestreId);
    }

    private static boolean aUnEnseignantActif(Module module) {
        return module.getEnseignant() != null && Boolean.TRUE.equals(module.getEnseignant().getActif());
    }

    private static Long enseignantId(Module module) {
        return module.getEnseignant() == null ? null : module.getEnseignant().getId();
    }

    private Semestre findSemestre(Long id) {
        return semestreRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Semestre introuvable avec l'id : " + id));
    }

    private Module findModule(Long id) {
        return moduleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Module introuvable avec l'id : " + id));
    }

    private Seance findSeance(Long id) {
        return seanceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Séance introuvable avec l'id : " + id));
    }

    static SeanceResponse toResponse(Seance seance) {
        Module module = seance.getModule();
        Semestre semestre = module.getSemestre();
        Enseignant enseignant = module.getEnseignant();
        return new SeanceResponse(
                seance.getId(),
                seance.getJour(),
                seance.getHeureDebut(),
                seance.getHeureFin(),
                seance.getSalle(),
                seance.getTypeSeance(),
                module.getId(),
                module.getCode(),
                module.getIntitule(),
                semestre.getId(),
                semestre.getCode(),
                semestre.getAnneeUniversitaire(),
                semestre.getFiliere().getCode(),
                enseignant == null ? null : enseignant.getId(),
                enseignant == null ? null : enseignant.getPrenom() + " " + enseignant.getNom()
        );
    }
}
