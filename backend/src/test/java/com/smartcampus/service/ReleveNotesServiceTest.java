package com.smartcampus.service;

import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import com.smartcampus.dto.HistoriqueAcademiqueResponse;
import com.smartcampus.dto.NoteHistoriqueResponse;
import com.smartcampus.dto.SemestreHistoriqueResponse;
import com.smartcampus.entity.Etudiant;
import com.smartcampus.entity.StatutDeliberation;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.repository.EtudiantRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReleveNotesServiceTest {

    @Mock
    private HistoriqueAcademiqueService historiqueAcademiqueService;

    @Mock
    private EtudiantRepository etudiantRepository;

    @InjectMocks
    private ReleveNotesService service;

    @Test
    void theTranscriptContainsHeaderGradesAveragesAndDecision() throws IOException {
        Etudiant youssef = new Etudiant("El Idrissi", "Youssef", "etudiant@smartcampus.ma", "hash", "DEMO-ETU-001",
                LocalDate.of(2003, 5, 14), "INSCRIT", null);
        youssef.setId(3L);
        when(etudiantRepository.findById(3L)).thenReturn(Optional.of(youssef));
        SemestreHistoriqueResponse s7 = new SemestreHistoriqueResponse(1L, "S7", "2026-2027", "ILSI - Ingénierie Logicielle",
                true, 13.55, StatutDeliberation.ADMIS, List.of(
                new NoteHistoriqueResponse(10L, "INF-401", "Architecture Microservices", 2.0, 4, 14.0, 15.5, 14.9,
                        StatutDeliberation.ADMIS),
                new NoteHistoriqueResponse(11L, "INF-402", "Génie logiciel", 2.0, 4, 11.0, 13.0, 12.2,
                        StatutDeliberation.ADMIS)));
        SemestreHistoriqueResponse s8 = new SemestreHistoriqueResponse(2L, "S8", "2026-2027", "ILSI - Ingénierie Logicielle",
                false, null, null, List.of(
                new NoteHistoriqueResponse(12L, "INF-403", "Cloud", 1.5, 3, 9.5, 10.0, 9.8, StatutDeliberation.RATTRAPAGE),
                new NoteHistoriqueResponse(13L, "INF-404", "Big Data", 1.5, 3, null, null, null, null)));
        SemestreHistoriqueResponse s9SansNote = new SemestreHistoriqueResponse(3L, "S9", "2027-2028",
                "ILSI - Ingénierie Logicielle", false, null, null, List.of(
                new NoteHistoriqueResponse(14L, "INF-501", "Sécurité", 2.0, 4, null, null, null, null)));
        when(historiqueAcademiqueService.historique(3L)).thenReturn(new HistoriqueAcademiqueResponse(3L,
                "Youssef El Idrissi", "DEMO-ETU-001", "ILSI - Ingénierie Logicielle", true, List.of(s7, s8, s9SansNote)));

        ReleveNotesService.ReleveGenere releve = service.releve(3L);

        assertThat(releve.nomFichier()).isEqualTo("releve-notes-DEMO-ETU-001.pdf");
        assertThat(new String(releve.contenu(), 0, 5)).isEqualTo("%PDF-");
        String texte = texte(releve.contenu());
        assertThat(texte).contains("École Nationale Supérieure d'Arts et Métiers", "RELEVÉ DE NOTES",
                "Youssef El Idrissi", "DEMO-ETU-001", "14/05/2003",
                "Semestre S7", "INF-401", "14,90", "13,55 / 20", "Admis",
                "Semestre S8", "Rattrapage", "Semestre incomplet");
        // Un semestre sans aucune note ne figure pas sur le releve.
        assertThat(texte).doesNotContain("Semestre S9");
    }

    @Test
    void aStudentWithoutGradesGetsAnExplicitMessage() throws IOException {
        Etudiant salma = new Etudiant("Amrani", "Salma", "etudiant2@smartcampus.ma", "hash", "DEMO/ETU 002",
                null, "INSCRIT", null);
        salma.setId(4L);
        salma.setActif(false);
        when(etudiantRepository.findById(4L)).thenReturn(Optional.of(salma));
        when(historiqueAcademiqueService.historique(4L)).thenReturn(new HistoriqueAcademiqueResponse(4L,
                "Salma Amrani", "DEMO/ETU 002", null, false, List.of()));

        ReleveNotesService.ReleveGenere releve = service.releve(4L);

        assertThat(releve.nomFichier()).isEqualTo("releve-notes-DEMO_ETU_002.pdf");
        assertThat(texte(releve.contenu())).contains("Aucune note", "Compte désactivé", "Non affecté");
    }

    @Test
    void unknownStudentIsNotFound() {
        when(etudiantRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.releve(99L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void formattingHelpers() {
        assertThat(ReleveNotesService.nombre(13.5, 2)).isEqualTo("13,50");
        assertThat(ReleveNotesService.nombre(null, 2)).isEqualTo("—");
        assertThat(ReleveNotesService.libelleStatut(StatutDeliberation.AJOURNE, "-")).isEqualTo("Ajourné");
        assertThat(ReleveNotesService.libelleStatut(null, "En attente")).isEqualTo("En attente");
        assertThat(ReleveNotesService.nomFichier(null)).isEqualTo("releve-notes-etudiant.pdf");
    }

    private static String texte(byte[] pdf) throws IOException {
        PdfReader reader = new PdfReader(pdf);
        try {
            PdfTextExtractor extracteur = new PdfTextExtractor(reader);
            StringBuilder texte = new StringBuilder();
            for (int page = 1; page <= reader.getNumberOfPages(); page++) {
                texte.append(extracteur.getTextFromPage(page)).append('\n');
            }
            return texte.toString();
        } finally {
            reader.close();
        }
    }
}
