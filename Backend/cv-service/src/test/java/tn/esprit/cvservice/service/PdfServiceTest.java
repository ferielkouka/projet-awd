package tn.esprit.cvservice.service;

import org.junit.jupiter.api.Test;
import tn.esprit.cvservice.entity.Cv;
import tn.esprit.cvservice.entity.CvSkill;
import tn.esprit.cvservice.entity.SkillLevel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PdfServiceTest {

    private final PdfService pdfService = new PdfService();

    @Test
    void generate_returnsAValidPdf() {
        Cv cv = new Cv();
        cv.setId(1L);
        cv.setStudentId("4d2441b7-2427-4002-9682-ef413c9978e7");
        cv.setTitle("CV Data Scientist");
        cv.setSummary("Étudiant ingénieur passionné par la data");
        cv.setLanguages("Français, Arabe, Anglais");
        CvSkill skill = new CvSkill();
        skill.setSkillName("Python");
        skill.setLevel(SkillLevel.ADVANCED);
        cv.addSkill(skill);

        byte[] pdf = pdfService.generate(cv);

        assertTrue(pdf.length > 0);
        assertEquals("%PDF", new String(pdf, 0, 4));
    }

    @Test
    void generate_acceptsEmptyOptionalFields() {
        Cv cv = new Cv();
        cv.setStudentId("4");
        cv.setTitle("CV minimal");

        byte[] pdf = pdfService.generate(cv);

        assertEquals("%PDF", new String(pdf, 0, 4));
    }

    @Test
    void probe_returnsAPdf() {
        assertTrue(pdfService.probe().length > 0);
    }
}
