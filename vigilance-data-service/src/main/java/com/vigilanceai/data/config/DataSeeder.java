package com.vigilanceai.data.config;

import com.vigilanceai.data.entity.AdverseEventReport;
import com.vigilanceai.data.entity.Drug;
import com.vigilanceai.data.entity.Outcome;
import com.vigilanceai.data.entity.Severity;
import com.vigilanceai.data.repository.AdverseEventReportRepository;
import com.vigilanceai.data.repository.DrugRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDate;
import java.util.List;

@Configuration
public class DataSeeder {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    @Bean
    CommandLineRunner seedDatabase(DrugRepository drugRepository, AdverseEventReportRepository reportRepository) {
        return args -> {
            if (drugRepository.count() > 0) {
                log.info("Database already contains {} drugs; skipping seed.", drugRepository.count());
                return;
            }

            Drug amoxicillin = drugRepository.save(new Drug(
                    "Amoxicillin",
                    "Amoxicillin trihydrate",
                    "Antibiotic (Beta-lactam)",
                    "Sandoz"
            ));
            Drug ibuprofen = drugRepository.save(new Drug(
                    "Ibuprofen",
                    "Ibuprofen",
                    "NSAID",
                    "Advil / Haleon"
            ));
            Drug warfarin = drugRepository.save(new Drug(
                    "Warfarin",
                    "Warfarin sodium",
                    "Anticoagulant",
                    "Bristol-Myers Squibb"
            ));
            Drug metformin = drugRepository.save(new Drug(
                    "Metformin",
                    "Metformin hydrochloride",
                    "Antidiabetic (Biguanide)",
                    "Merck"
            ));
            Drug atorvastatin = drugRepository.save(new Drug(
                    "Atorvastatin",
                    "Atorvastatin calcium",
                    "Statin (Lipid-lowering)",
                    "Pfizer"
            ));

            List<AdverseEventReport> reports = List.of(
                    new AdverseEventReport(
                            "VIG-2026-0001",
                            "Anaphylactic shock",
                            "Sudden onset urticaria, bronchospasm, and hypotension 20 minutes after first oral dose of Amoxicillin 500mg.",
                            Severity.LIFE_THREATENING,
                            Outcome.RECOVERED,
                            34,
                            "F",
                            LocalDate.of(2026, 1, 14),
                            "Physician",
                            amoxicillin
                    ),
                    new AdverseEventReport(
                            "VIG-2026-0002",
                            "Maculopapular rash",
                            "Diffuse pruritic maculopapular eruption appearing on day 5 of Amoxicillin therapy for sinusitis.",
                            Severity.MILD,
                            Outcome.RECOVERED,
                            27,
                            "M",
                            LocalDate.of(2026, 2, 3),
                            "Pharmacist",
                            amoxicillin
                    ),
                    new AdverseEventReport(
                            "VIG-2026-0003",
                            "Upper gastrointestinal bleeding",
                            "Melena and epigastric pain following two weeks of high-dose Ibuprofen (2400mg/day) without gastroprotection.",
                            Severity.SEVERE,
                            Outcome.RECOVERING,
                            62,
                            "M",
                            LocalDate.of(2026, 2, 19),
                            "Physician",
                            ibuprofen
                    ),
                    new AdverseEventReport(
                            "VIG-2026-0004",
                            "Acute kidney injury",
                            "Elevated serum creatinine (2.4 mg/dL) and reduced urine output after 7 days of Ibuprofen in a dehydrated patient.",
                            Severity.MODERATE,
                            Outcome.RECOVERED,
                            55,
                            "F",
                            LocalDate.of(2026, 3, 10),
                            "Physician",
                            ibuprofen
                    ),
                    new AdverseEventReport(
                            "VIG-2026-0005",
                            "Major epistaxis with elevated INR",
                            "Prolonged bilateral nasal bleeding with INR of 7.8 during concomitant Warfarin and antibiotic therapy.",
                            Severity.SEVERE,
                            Outcome.RECOVERED,
                            71,
                            "M",
                            LocalDate.of(2026, 4, 2),
                            "Physician",
                            warfarin
                    ),
                    new AdverseEventReport(
                            "VIG-2026-0006",
                            "Intracranial hemorrhage",
                            "Sudden neurological deficit with CT-confirmed subdural hematoma; patient on long-term Warfarin with INR 6.2.",
                            Severity.LIFE_THREATENING,
                            Outcome.FATAL,
                            79,
                            "F",
                            LocalDate.of(2026, 5, 11),
                            "Physician",
                            warfarin
                    ),
                    new AdverseEventReport(
                            "VIG-2026-0007",
                            "Lactic acidosis",
                            "Severe metabolic acidosis (lactate 8.1 mmol/L) in a patient with worsening renal impairment on Metformin.",
                            Severity.LIFE_THREATENING,
                            Outcome.RECOVERING,
                            68,
                            "M",
                            LocalDate.of(2026, 6, 8),
                            "Physician",
                            metformin
                    ),
                    new AdverseEventReport(
                            "VIG-2026-0008",
                            "Rhabdomyolysis",
                            "Generalized myalgia, dark urine, and markedly elevated CK (>12,000 U/L) 6 weeks after starting Atorvastatin 80mg.",
                            Severity.SEVERE,
                            Outcome.RECOVERED,
                            58,
                            "F",
                            LocalDate.of(2026, 7, 22),
                            "Pharmacist",
                            atorvastatin
                    )
            );

            reportRepository.saveAll(reports);
            log.info("Seeded {} drugs and {} adverse event reports into MySQL.", drugRepository.count(), reportRepository.count());
        };
    }
}
