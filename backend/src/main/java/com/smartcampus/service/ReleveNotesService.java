package com.smartcampus.service;

import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.ColumnText;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfWriter;
import com.smartcampus.dto.HistoriqueAcademiqueResponse;
import com.smartcampus.dto.NoteHistoriqueResponse;
import com.smartcampus.dto.SemestreHistoriqueResponse;
import com.smartcampus.entity.Etudiant;
import com.smartcampus.entity.StatutDeliberation;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.repository.EtudiantRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Releve de notes PDF (SMAR-18 / US-13) : en-tete ENSAM, notes et moyennes par semestre, decision.
 * Il reprend l'historique academique (SMAR-10), donc la meme regle de calcul que la deliberation (SMAR-17).
 * Seuls les semestres ou l'etudiant a au moins une note figurent sur le releve.
 */
@Service
@Transactional(readOnly = true)
public class ReleveNotesService {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.FRANCE);
    private static final DateTimeFormatter DATE_HEURE = DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm", Locale.FRANCE);
    private static final Color GRIS_ENTETE = new Color(0xE2, 0xE8, 0xF0);
    private static final Color BLEU_ENSAM = new Color(0x00, 0x48, 0x8A);

    private final HistoriqueAcademiqueService historiqueAcademiqueService;
    private final EtudiantRepository etudiantRepository;

    public ReleveNotesService(HistoriqueAcademiqueService historiqueAcademiqueService,
                              EtudiantRepository etudiantRepository) {
        this.historiqueAcademiqueService = historiqueAcademiqueService;
        this.etudiantRepository = etudiantRepository;
    }

    public ReleveGenere releve(Long etudiantId) {
        Etudiant etudiant = etudiantRepository.findById(etudiantId)
                .orElseThrow(() -> new ResourceNotFoundException("Étudiant introuvable"));
        HistoriqueAcademiqueResponse historique = historiqueAcademiqueService.historique(etudiantId);
        List<SemestreHistoriqueResponse> semestres = historique.semestres().stream()
                .filter(semestre -> semestre.notes().stream().anyMatch(ReleveNotesService::aUneNote))
                .toList();
        return new ReleveGenere(nomFichier(etudiant.getCne()), pdf(etudiant, historique, semestres));
    }

    static String nomFichier(String cne) {
        String propre = cne == null ? "etudiant" : cne.replaceAll("[^A-Za-z0-9_-]", "_");
        return "releve-notes-" + propre + ".pdf";
    }

    private byte[] pdf(Etudiant etudiant, HistoriqueAcademiqueResponse historique,
                       List<SemestreHistoriqueResponse> semestres) {
        LocalDateTime maintenant = LocalDateTime.now();
        try (ByteArrayOutputStream sortie = new ByteArrayOutputStream()) {
            Polices polices = new Polices();
            Document document = new Document(PageSize.A4, 40, 40, 40, 50);
            PdfWriter writer = PdfWriter.getInstance(document, sortie);
            writer.setPageEvent(new PiedDePage(polices.petite, historique.nomComplet(), maintenant));
            document.addTitle("Relevé de notes — " + historique.nomComplet());
            document.addCreator("SmartCampus");
            document.open();

            entete(document, polices);
            identite(document, polices, etudiant, historique);
            if (semestres.isEmpty()) {
                Paragraph vide = new Paragraph("Aucune note n'est encore enregistrée pour cet étudiant.", polices.normale);
                vide.setSpacingBefore(16);
                document.add(vide);
            }
            for (SemestreHistoriqueResponse semestre : semestres) {
                semestre(document, polices, semestre);
            }
            legende(document, polices);
            document.close();
            return sortie.toByteArray();
        } catch (DocumentException | IOException exception) {
            throw new IllegalStateException("Impossible de générer le relevé de notes PDF", exception);
        }
    }

    private static void entete(Document document, Polices polices) {
        centre(document, "Royaume du Maroc — Université Moulay Ismaïl", polices.petite, 0);
        Font titreEcole = new Font(polices.titre);
        titreEcole.setColor(BLEU_ENSAM);
        centre(document, "École Nationale Supérieure d'Arts et Métiers — Meknès", titreEcole, 2);
        Paragraph titre = new Paragraph("RELEVÉ DE NOTES", polices.sousTitre);
        titre.setAlignment(Element.ALIGN_CENTER);
        titre.setSpacingBefore(14);
        titre.setSpacingAfter(12);
        document.add(titre);
    }

    private static void centre(Document document, String texte, Font police, float espaceAvant) {
        Paragraph paragraphe = new Paragraph(texte, police);
        paragraphe.setAlignment(Element.ALIGN_CENTER);
        paragraphe.setSpacingBefore(espaceAvant);
        document.add(paragraphe);
    }

    private static void identite(Document document, Polices polices, Etudiant etudiant,
                                 HistoriqueAcademiqueResponse historique) {
        PdfPTable table = new PdfPTable(new float[]{1.3f, 3f});
        table.setWidthPercentage(100);
        ligneIdentite(table, polices, "Nom et prénom", historique.nomComplet());
        ligneIdentite(table, polices, "CNE", historique.cne());
        if (etudiant.getDateNaissance() != null) {
            ligneIdentite(table, polices, "Date de naissance", etudiant.getDateNaissance().format(DATE));
        }
        ligneIdentite(table, polices, "Filière", historique.filiere() == null ? "Non affecté" : historique.filiere());
        if (Boolean.FALSE.equals(historique.actif())) {
            ligneIdentite(table, polices, "Statut", "Compte désactivé");
        }
        document.add(table);
    }

    private static void ligneIdentite(PdfPTable table, Polices polices, String libelle, String valeur) {
        PdfPCell cellLibelle = new PdfPCell(new Phrase(libelle, polices.gras));
        cellLibelle.setBorder(Rectangle.NO_BORDER);
        cellLibelle.setPadding(3);
        table.addCell(cellLibelle);
        PdfPCell cellValeur = new PdfPCell(new Phrase(valeur, polices.normale));
        cellValeur.setBorder(Rectangle.NO_BORDER);
        cellValeur.setPadding(3);
        table.addCell(cellValeur);
    }

    private static void semestre(Document document, Polices polices, SemestreHistoriqueResponse semestre) {
        Paragraph titre = new Paragraph("Semestre " + semestre.semestreCode() + " — Année universitaire "
                + semestre.anneeUniversitaire() + " — " + semestre.filiere(), polices.sousTitre);
        titre.setSpacingBefore(16);
        titre.setSpacingAfter(6);
        document.add(titre);

        PdfPTable table = new PdfPTable(new float[]{1.1f, 3.3f, 0.7f, 1.1f, 0.9f, 0.9f, 1f, 1.2f});
        table.setWidthPercentage(100);
        table.setHeaderRows(1);
        for (String colonne : List.of("Code", "Module", "Coef.", "Crédits", "CC", "Examen", "Moyenne", "Résultat")) {
            PdfPCell cellule = new PdfPCell(new Phrase(colonne, polices.gras));
            cellule.setBackgroundColor(GRIS_ENTETE);
            cellule.setPadding(5);
            table.addCell(cellule);
        }
        for (NoteHistoriqueResponse note : semestre.notes()) {
            cellule(table, note.moduleCode(), polices.normale, Element.ALIGN_LEFT);
            cellule(table, note.moduleIntitule(), polices.normale, Element.ALIGN_LEFT);
            cellule(table, nombre(note.coefficient(), 1), polices.normale, Element.ALIGN_RIGHT);
            cellule(table, note.credits() == null ? "—" : String.valueOf(note.credits()), polices.normale, Element.ALIGN_RIGHT);
            cellule(table, nombre(note.noteCC(), 2), polices.normale, Element.ALIGN_RIGHT);
            cellule(table, nombre(note.noteExamen(), 2), polices.normale, Element.ALIGN_RIGHT);
            cellule(table, nombre(note.moyenneModule(), 2), polices.gras, Element.ALIGN_RIGHT);
            cellule(table, libelleStatut(note.statut(), "En attente"), polices.normale, Element.ALIGN_LEFT);
        }
        document.add(table);

        Paragraph bilan = new Paragraph();
        bilan.setSpacingBefore(5);
        if (semestre.complet()) {
            bilan.add(new Chunk("Moyenne du semestre : ", polices.normale));
            bilan.add(new Chunk(nombre(semestre.moyenneSemestre(), 2) + " / 20", polices.gras));
            bilan.add(new Chunk("    Décision du jury : ", polices.normale));
            bilan.add(new Chunk(libelleStatut(semestre.statutDeliberation(), "—"), polices.gras));
        } else {
            bilan.add(new Chunk("Semestre incomplet : la moyenne et la décision seront établies quand tous les "
                    + "modules seront notés.", polices.italique));
        }
        document.add(bilan);
    }

    private static void cellule(PdfPTable table, String texte, Font police, int alignement) {
        PdfPCell cellule = new PdfPCell(new Phrase(texte == null ? "—" : texte, police));
        cellule.setPadding(4);
        cellule.setHorizontalAlignment(alignement);
        table.addCell(cellule);
    }

    private static void legende(Document document, Polices polices) {
        Paragraph legende = new Paragraph("Moyenne de module = CC × 40 % + Examen × 60 %. Moyenne de semestre "
                + "pondérée par les coefficients. Décision : Admis à partir de 12/20, Rattrapage à partir de 8/20, "
                + "Ajourné en dessous.", polices.petite);
        legende.setSpacingBefore(18);
        document.add(legende);
    }

    static String libelleStatut(StatutDeliberation statut, String siAbsent) {
        if (statut == null) {
            return siAbsent;
        }
        return switch (statut) {
            case ADMIS -> "Admis";
            case RATTRAPAGE -> "Rattrapage";
            case AJOURNE -> "Ajourné";
        };
    }

    static String nombre(Double valeur, int decimales) {
        return valeur == null ? "—" : String.format(Locale.FRANCE, "%." + decimales + "f", valeur);
    }

    private static boolean aUneNote(NoteHistoriqueResponse note) {
        return note.noteCC() != null || note.noteExamen() != null;
    }

    /** Contenu du releve et nom de fichier propose au telechargement. */
    public record ReleveGenere(String nomFichier, byte[] contenu) {
    }

    /** Helvetica en CP1252 : accents francais, tirets et signe de multiplication. */
    private static final class Polices {
        private final Font titre;
        private final Font sousTitre;
        private final Font normale;
        private final Font gras;
        private final Font italique;
        private final Font petite;

        private Polices() throws IOException {
            BaseFont helvetica = BaseFont.createFont(BaseFont.HELVETICA, BaseFont.CP1252, BaseFont.NOT_EMBEDDED);
            BaseFont helveticaGras = BaseFont.createFont(BaseFont.HELVETICA_BOLD, BaseFont.CP1252, BaseFont.NOT_EMBEDDED);
            BaseFont helveticaItalique = BaseFont.createFont(BaseFont.HELVETICA_OBLIQUE, BaseFont.CP1252,
                    BaseFont.NOT_EMBEDDED);
            titre = new Font(helveticaGras, 14);
            sousTitre = new Font(helveticaGras, 11);
            normale = new Font(helvetica, 9);
            gras = new Font(helveticaGras, 9);
            italique = new Font(helveticaItalique, 9);
            petite = new Font(helvetica, 8, Font.NORMAL, Color.DARK_GRAY);
        }
    }

    /** Pied de page : nom de l'etudiant, date d'edition et numero de page. */
    private static final class PiedDePage extends PdfPageEventHelper {
        private final Font police;
        private final String etudiant;
        private final LocalDateTime edition;

        private PiedDePage(Font police, String etudiant, LocalDateTime edition) {
            this.police = police;
            this.etudiant = etudiant;
            this.edition = edition;
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            String texte = "SmartCampus — Relevé de notes de " + etudiant + " — édité le " + edition.format(DATE_HEURE)
                    + " — page " + writer.getPageNumber();
            ColumnText.showTextAligned(writer.getDirectContent(), Element.ALIGN_CENTER, new Phrase(texte, police),
                    (document.left() + document.right()) / 2, document.bottom() - 25, 0);
        }
    }
}
