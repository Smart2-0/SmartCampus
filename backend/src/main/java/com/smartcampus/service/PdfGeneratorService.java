package com.smartcampus.service;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.smartcampus.dto.HistoriqueAcademiqueResponse;
import com.smartcampus.dto.NoteResponse;
import com.smartcampus.dto.SemestreHistoriqueResponse;
import com.smartcampus.entity.Etudiant;
import com.smartcampus.repository.EtudiantRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;

@Service
@Transactional(readOnly = true)
public class PdfGeneratorService {
    private static final String BRAND = "École Nationale Supérieure d'Arts et Métiers — Meknès";
    private final NoteService noteService;
    private final EtudiantRepository etudiantRepository;

    public PdfGeneratorService(NoteService noteService, EtudiantRepository etudiantRepository) {
        this.noteService = noteService;
        this.etudiantRepository = etudiantRepository;
    }

    public byte[] generateOfficialTranscript(Long studentId, String requesterEmail) {
        HistoriqueAcademiqueResponse history = noteService.academicHistory(studentId, requesterEmail);
        Etudiant student = etudiantRepository.findById(studentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Étudiant introuvable"));

        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 38, 38, 42, 38);
            PdfWriter.getInstance(document, output);
            document.open();
            Font titleFont = font(16, Font.BOLD);
            Font headingFont = font(11, Font.BOLD);
            Font normalFont = font(9, Font.NORMAL);
            Font smallBold = font(9, Font.BOLD);

            Paragraph brand = new Paragraph(BRAND, titleFont);
            brand.setAlignment(Paragraph.ALIGN_CENTER);
            document.add(brand);
            Paragraph title = new Paragraph("RELEVÉ DE NOTES", headingFont);
            title.setAlignment(Paragraph.ALIGN_CENTER);
            title.setSpacingBefore(12);
            title.setSpacingAfter(14);
            document.add(title);

            document.add(new Paragraph("Étudiant : " + history.nomComplet(), normalFont));
            document.add(new Paragraph("CNE : " + history.cne(), normalFont));
            document.add(new Paragraph("Filière : " + (student.getFiliere() == null
                    ? "Non renseignée" : student.getFiliere().getIntitule()), normalFont));
            document.add(new Paragraph("Date d'édition : " + LocalDate.now(), normalFont));

            for (SemestreHistoriqueResponse semester : history.semestres()) {
                Paragraph semesterTitle = new Paragraph(
                        "Semestre " + semester.code() + " — " + semester.anneeUniversitaire()
                                + " — " + semester.filiereCode() + " " + semester.filiereIntitule(), headingFont);
                semesterTitle.setSpacingBefore(14);
                semesterTitle.setSpacingAfter(5);
                document.add(semesterTitle);

                PdfPTable table = new PdfPTable(new float[]{4.3f, 1.1f, 1.25f, 1.3f, 1.45f});
                table.setWidthPercentage(100);
                addHeader(table, "Module", smallBold);
                addHeader(table, "CC / 20", smallBold);
                addHeader(table, "Examen / 20", smallBold);
                addHeader(table, "Moyenne / 20", smallBold);
                addHeader(table, "Décision", smallBold);
                if (semester.notes().isEmpty()) {
                    PdfPCell empty = new PdfPCell(new Phrase("Aucune note enregistrée", normalFont));
                    empty.setColspan(5);
                    empty.setPadding(6);
                    table.addCell(empty);
                } else {
                    for (NoteResponse note : semester.notes()) {
                        addCell(table, note.moduleCode() + " — " + note.moduleIntitule(), normalFont);
                        addCell(table, score(note.noteCC()), normalFont);
                        addCell(table, score(note.noteExamen()), normalFont);
                        addCell(table, score(note.moyenneModule()), normalFont);
                        addCell(table, note.statutDeliberation() == null
                                ? "En attente" : note.statutDeliberation().name(), normalFont);
                    }
                }
                document.add(table);
                Paragraph summary = new Paragraph("Moyenne du semestre : " + score(semester.moyenne())
                        + "    Décision : " + (semester.statut() == null ? "En attente" : semester.statut()),
                        smallBold);
                summary.setSpacingBefore(4);
                document.add(summary);
            }
            if (history.semestres().isEmpty()) {
                document.add(new Paragraph("Aucune note ou donnée de semestre n'est encore enregistrée.", normalFont));
            }
            document.close();
            return output.toByteArray();
        } catch (DocumentException | IOException exception) {
            throw new IllegalStateException("Impossible de générer le relevé PDF", exception);
        }
    }

    private Font font(float size, int style) throws DocumentException, IOException {
        BaseFont baseFont = BaseFont.createFont(BaseFont.HELVETICA, BaseFont.CP1252, BaseFont.NOT_EMBEDDED);
        return new Font(baseFont, size, style);
    }

    private void addHeader(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setPadding(6);
        cell.setGrayFill(0.88f);
        table.addCell(cell);
    }

    private void addCell(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text == null ? "—" : text, font));
        cell.setPadding(5);
        table.addCell(cell);
    }

    private String score(Double value) {
        return value == null ? "—" : String.format(java.util.Locale.FRANCE, "%.2f", value);
    }
}
