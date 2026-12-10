package com.smartcampus.service;

import com.smartcampus.dto.HistoriqueAcademiqueResponse;
import com.smartcampus.dto.NoteResponse;
import com.smartcampus.dto.SemestreHistoriqueResponse;
import com.smartcampus.repository.EtudiantRepository;
import com.smartcampus.entity.Etudiant;
import com.smartcampus.entity.StatutDeliberation;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PdfGeneratorServiceTest {
    @Mock private NoteService noteService;
    @Mock private EtudiantRepository etudiantRepository;

    @Test
    void generatedPdfContainsStudentGradesAndDecision() throws Exception {
        Etudiant student = mock(Etudiant.class);
        when(noteService.academicHistory(15L, "student@smartcampus.ma"))
                .thenReturn(new HistoriqueAcademiqueResponse(15L, "Salma Test", "CNE15", List.of(
                        new SemestreHistoriqueResponse(2L, "S1", "2026-2027", "ILSI", "Informatique",
                                13.0, "ADMIS", List.of(new NoteResponse(3L, 15L, "Salma Test", 4L,
                                "JAVA", "Programmation Java", 12.0, 13.67, 13.0,
                                StatutDeliberation.ADMIS, null))))));
        when(etudiantRepository.findById(15L)).thenReturn(Optional.of(student));

        byte[] pdf = new PdfGeneratorService(noteService, etudiantRepository)
                .generateOfficialTranscript(15L, "student@smartcampus.ma");

        assertThat(pdf).isNotEmpty();
        assertThat(new String(pdf, 0, 4, java.nio.charset.StandardCharsets.US_ASCII)).isEqualTo("%PDF");
        PdfReader reader = new PdfReader(pdf);
        String text = new PdfTextExtractor(reader).getTextFromPage(1);
        reader.close();
        assertThat(text).contains("RELEVÉ DE NOTES", "Salma Test", "CNE15", "Programmation Java", "13,67", "ADMIS");
    }
}
