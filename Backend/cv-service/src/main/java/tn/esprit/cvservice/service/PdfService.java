package tn.esprit.cvservice.service;

import com.lowagie.text.Document;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;
import tn.esprit.cvservice.entity.Cv;
import tn.esprit.cvservice.entity.CvSkill;
import tn.esprit.cvservice.exception.PdfGenerationException;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** Génère le document PDF d'un CV (OpenPDF), en mémoire, sans fichier temporaire. */
@Service
public class PdfService {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public byte[] generate(Cv cv) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 50, 50, 50, 50);
        try {
            PdfWriter.getInstance(document, out);
            document.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 20);
            Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13);
            Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 11);
            Font footerFont = FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 9);

            document.add(new Paragraph(nullToEmpty(cv.getTitle()), titleFont));
            document.add(new Paragraph("Référence étudiant : " + cv.getStudentId(), bodyFont));

            addSection(document, "Résumé professionnel", cv.getSummary(), sectionFont, bodyFont);
            addSection(document, "Formation", cv.getEducation(), sectionFont, bodyFont);
            addSection(document, "Expérience", cv.getExperience(), sectionFont, bodyFont);
            addSection(document, "Langues", cv.getLanguages(), sectionFont, bodyFont);

            if (!cv.getSkills().isEmpty()) {
                addHeading(document, "Compétences", sectionFont);
                for (CvSkill skill : cv.getSkills()) {
                    String level = skill.getLevel() == null ? "" : " (" + skill.getLevel() + ")";
                    document.add(new Paragraph("- " + skill.getSkillName() + level, bodyFont));
                }
            }

            Paragraph footer = new Paragraph(
                    "Document généré par CV Service le " + LocalDate.now().format(DATE_FORMAT), footerFont);
            footer.setSpacingBefore(24f);
            document.add(footer);

            document.close();
        } catch (Exception e) {
            throw new PdfGenerationException("Erreur lors de la génération du PDF du CV " + cv.getId(), e);
        }
        return out.toByteArray();
    }

    /** Génère un petit PDF de test : utilisé par l'indicateur de santé du moteur PDF. */
    public byte[] probe() {
        Cv probe = new Cv();
        probe.setStudentId("health-probe");
        probe.setTitle("Health probe");
        return generate(probe);
    }

    private void addHeading(Document document, String title, Font font) throws Exception {
        Paragraph heading = new Paragraph(title, font);
        heading.setSpacingBefore(14f);
        heading.setSpacingAfter(4f);
        document.add(heading);
    }

    private void addSection(Document document, String title, String text, Font sectionFont, Font bodyFont)
            throws Exception {
        if (text == null || text.isBlank()) {
            return;
        }
        addHeading(document, title, sectionFont);
        document.add(new Paragraph(text, bodyFont));
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
