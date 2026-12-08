package com.smartcampus.service;

import com.smartcampus.dto.HistoriqueAcademiqueResponse;
import com.smartcampus.repository.EtudiantRepository;
import com.smartcampus.entity.Etudiant;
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
    void generatesANonEmptyPdfForAnAuthorizedTranscript() {
        Etudiant student = mock(Etudiant.class);
        when(noteService.academicHistory(15L, "student@smartcampus.ma"))
                .thenReturn(new HistoriqueAcademiqueResponse(15L, "Salma Test", "CNE15", List.of()));
        when(etudiantRepository.findById(15L)).thenReturn(Optional.of(student));

        byte[] pdf = new PdfGeneratorService(noteService, etudiantRepository)
                .generateOfficialTranscript(15L, "student@smartcampus.ma");

        assertThat(pdf).isNotEmpty();
        assertThat(new String(pdf, 0, 4, java.nio.charset.StandardCharsets.US_ASCII)).isEqualTo("%PDF");
    }
}
