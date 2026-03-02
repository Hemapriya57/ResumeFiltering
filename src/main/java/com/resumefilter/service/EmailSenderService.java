package com.resumefilter.service;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.resumefilter.dto.JobDescriptionRequestDTO;
import com.resumefilter.exception.JobCreationException;
import com.resumefilter.model.JobDescription;
import com.resumefilter.model.Skills;
import com.resumefilter.repository.JobDescriptionRepository;
import com.resumefilter.repository.SkillsRepository;
import com.resumefilter.util.EmailHtmlLoader;

import jakarta.transaction.Transactional;

@Service
public class EmailSenderService {

	@Autowired
	JobDescriptionRepository jobRepo;

	@Autowired
	SkillsRepository skillRepo;

	@Autowired
	JavaMailSender mailSender;

	@Autowired
	EmailHtmlLoader emailHtmlLoader;
	
	

//	@Autowired
//	SendMail sendMail;

//	  public JobDescriptionService(JobDescriptionRepository jobRepo) {
//	        this.jobRepo = jobRepo;
//	    }
	
	private static final Logger log = LoggerFactory.getLogger(EmailSenderService.class);


	List<String> skillsHeadingName = List.of("skills", "Technical Expertise", "Technical Skills");
	List<String> lowerCaseSkillsHeadingName = skillsHeadingName.stream().map(String::toLowerCase).toList();
	Set<String> stopHeadings = Set.of(
	            "experience",
	            "work experience",
	            "education",
	            "projects",
	            "certifications",
	            "summary",
	            "profile"
	    );

	List<String> mailExtension = List.of("@gmail.com", "@yahoo.com", "@outlook.com");

//	public String read(String fileName, InputStream inputStream, MultipartFile file, Long jobId) {
//
//		if (fileName == null || inputStream == null) {
//			throw new IllegalArgumentException("File name or input stream is null");
//		}
//
//		try {
//			if (fileName.toLowerCase().endsWith(".pdf")) {
////	            	InputStream input = file.getInputStream(); // MultipartFile
////		        	String pdfText = readPdf(inputStream);
//
//				return readPdf(inputStream, jobId);
//			}
//
//			if (fileName.toLowerCase().endsWith(".docx")) {
////	            	InputStream input = file.getInputStream(); // MultipartFile
////		        	String docxText = readPdf(inputStream);
//				return readDocx(inputStream, jobId);
//			}
//
//			throw new IllegalArgumentException("Unsupported file type: " + fileName);
//
//		} catch (Exception e) {
//			throw new RuntimeException("Failed to read document", e);
//		}
//	}
	public String read(String fileName, MultipartFile file, Long jobId) {

	    if (fileName == null || file == null || file.isEmpty()) {
	        throw new IllegalArgumentException("File name or file is null/empty");
	    }

	    try (InputStream inputStream = file.getInputStream()) {

	        if (fileName.toLowerCase().endsWith(".pdf")) {
	            return readPdf(inputStream, jobId);
	        }

//	        if (fileName.toLowerCase().endsWith(".docx")) {
//	            return readDocx(inputStream, jobId);
//	        }
	        if (fileName.toLowerCase().endsWith(".docx")) {

	            // Save DOCX temporarily
	            File docxFile = File.createTempFile("resume_", ".docx");
	            file.transferTo(docxFile);

	            // Convert DOCX → PDF
	            File pdfFile = convert(docxFile);

	            // Read PDF using EXISTING logic
	            try (InputStream pdfInputStream = new FileInputStream(pdfFile)) {
	                return readPdf(pdfInputStream, jobId);
	            } finally {
	                //Cleanup
	                docxFile.delete();
	                pdfFile.delete();
	            }
	        }

	        throw new IllegalArgumentException("Unsupported file type: " + fileName);

	    } catch (Exception e) {
	    	log.error("Resume processing failed", e);
	        throw new RuntimeException("Failed to read document", e);
	    }
	}


	private String readPdf(InputStream inputStream, Long jobId) throws Exception {

		try (PDDocument document = PDDocument.load(inputStream)) {
			PDFTextStripper stripper = new PDFTextStripper();
			String text = stripper.getText(document);
			String toMail = extractMailId(text);

			// Extract resume skills
			String userSkills = extractSkillsSection(text);

			List<String> userSkillList = Arrays.stream(userSkills.toLowerCase().split("[,\\n|/;]+"))
					.filter(skill -> !skill.isBlank()).distinct().collect(Collectors.toList());

			// Fetch job skills from DB
			List<Skills> allSkills = skillRepo.findByJobDescription_JobId(jobId);

			int totalSkills = allSkills.size();
			int matchedSkills = 0;

			// Mandatory skill check
			for (Skills skill : allSkills) {

				String skillName = skill.getSkillName().toLowerCase();
				boolean isMandatory = Boolean.TRUE.equals(skill.getMandatory());

				boolean matched = userSkillList.stream().anyMatch(userSkill -> userSkill.contains(skillName));

				// If mandatory skill missing → reject
				if (isMandatory && !matched) {
					sendingRejectMailToCandidate(toMail);
					return "Resume rejected: Mandatory skill missing → " + skillName;
				}

				// Count matched skills (mandatory + optional)
				if (matched) {
					matchedSkills++;
				}
			}

			// Percentage calculation
			double percentage = ((double) matchedSkills / totalSkills) * 100;

			sendingMailToCandidate(toMail);
			// Final decision
			return "Resume accepted | Match Percentage: " + String.format("%.2f", percentage) + "%";
		}
	}


	    public File convert(File docxFile) throws Exception {

	        File pdfFile = new File(
	                docxFile.getParent(),
	                docxFile.getName().replace(".docx", ".pdf")
	        );

	        ProcessBuilder pb = new ProcessBuilder(
	                "C:\\Program Files\\LibreOffice\\program\\soffice.exe",
	                "--headless",
	                "--convert-to", "pdf",
	                "--outdir", docxFile.getParent(),
	                docxFile.getAbsolutePath()
	        );

	        pb.redirectErrorStream(true);
	        Process process = pb.start();
	        process.waitFor();

	        return pdfFile;
	    }


	private String readDocx(InputStream inputStream, Long jobId) throws Exception {
		try (XWPFDocument document = new XWPFDocument(inputStream);
		     XWPFWordExtractor extractor = new XWPFWordExtractor(document)) {
			String text = extractor.getText();

			//Extract candidate email
			String toMail = extractMailId(text);
			
			String userSkills = extractSkillsSection(text);
			System.out.print("skills from resume "+ userSkills);
			
			List<String> userSkillList = Arrays.stream(userSkills.toLowerCase().split("[,\\n|/;]+"))
							.filter(skill -> !skill.isBlank()).distinct().collect(Collectors.toList());
							
			List<Skills> allSkills = skillRepo.findByJobDescription_JobId(jobId);
			System.out.print("skills from db" + allSkills);
			
			int totalSkills = allSkills.size();
			int matchedSkills = 0;
			
			for (Skills skill : allSkills) {

						String skillName = skill.getSkillName().toLowerCase();
						boolean isMandatory = Boolean.TRUE.equals(skill.getMandatory());

						boolean matched = userSkillList.stream().anyMatch(userSkill -> userSkill.contains(skillName));

						// If mandatory skill missing → reject
						if (isMandatory && !matched) {
							sendingRejectMailToCandidate(toMail);
							return "Resume rejected: Mandatory skill missing → " + skillName;
						}

						// Count matched skills (mandatory + optional)
						if (matched) {
							matchedSkills++;
						}
					}

					// Percentage calculation
					double percentage = ((double) matchedSkills / totalSkills) * 100;

					sendingMailToCandidate(toMail);
					// Final decision
					return "Resume accepted | Match Percentage: " + String.format("%.2f", percentage) + "%";
				}
			}

	
	// extract the skills in the skill heading
//	private String extractSkillsSection(String text) {
//		try {
////			PDFTextStripper stripper = new PDFTextStripper();
////			String text = stripper.getText(document);
//
//			String[] lines = text.split("\\r?\\n|\\t");
//			System.out.print("lines extract from resume"+ Arrays.toString(lines));
//			
//			StringBuilder skillsSection = new StringBuilder();
//			boolean isSkillSection = false;
//
//			for (String line : lines) {
//				line = line.trim().toLowerCase();
//
//				String normalizedLine = line
//				        .toLowerCase()
//				        .replaceAll("[^a-z ]", "")   // remove symbols
//				        .replaceAll("\\s+", " ")     // collapse multiple spaces
//				        .trim();
//
//				// Check heading from List
////				if (lowerCaseSkillsHeadingName.contains(line.toLowerCase())) {
////					isSkillSection = true;
////					continue;
////				}
//				if (lowerCaseSkillsHeadingName.stream()
//				        .anyMatch(normalizedLine::contains)) {
//				    isSkillSection = true;
//				}
//
//
//				if (isSkillSection) {
//					skillsSection.append(line).append(" ");
//				}
//				// Stop when next section starts (EXPERIENCE, EDUCATION etc.)
////				if (isSkillSection && line.matches("^[a-z ,:.]{3,}$") && !lowerCaseSkillsHeadingName.contains(line)) {
////					break;
////				}
////				  if (isSkillSection && lowerCaseSkillsHeadingName.contains(line)) {
////			            break;
////			        }
//				 if (isSkillSection &&
//			                stopHeadings.stream().anyMatch(normalizedLine::equals)) {
//			            break;
//			        }
//
//				// Collect skills
////				if (isSkillSection) {
////					skillsSection.append(line).append(" ");
////				}
//			}
//			System.out.println(skillsSection.toString());
//			return skillsSection.toString();
//		} catch (Exception e) {
//			throw new JobCreationException("Unable to read the pdf");
//		}
//	}
	private String extractSkillsSection(String text) {
	    try {
	        String[] lines = text.split("\\r?\\n|\\t");
	        StringBuilder skillsSection = new StringBuilder();
	        boolean isSkillSection = false;

	        for (String line : lines) {

	            String normalizedLine = line.toLowerCase()
	                    .replaceAll("[^a-z ]", "")
	                    .replaceAll("\\s+", " ")
	                    .trim();

	            // START SKILLS SECTION
	            if (!isSkillSection &&
	                    lowerCaseSkillsHeadingName.stream()
	                            .anyMatch(s -> normalizedLine.equals(s))) {
	                isSkillSection = true;
	                continue; // do not include heading
	            }

	            // STOP WHEN NEXT SECTION STARTS
	            if (isSkillSection &&
	                    stopHeadings.stream()
	                            .anyMatch(normalizedLine::contains)) {
	                break;
	            }

	            // COLLECT SKILLS
	            if (isSkillSection && !normalizedLine.isEmpty()) {
	                skillsSection.append(line.trim()).append(" ");
	            }
	        }

	        return skillsSection.toString().trim();

	    } catch (Exception e) {
	        throw new JobCreationException("Unable to read the resume");
	    }
	}


	private String extractMailId(String text) throws IOException {

//		PDFTextStripper stripper = new PDFTextStripper();
//		String text = stripper.getText(document);

		// Email regex (domain-independent)
		Pattern pattern = Pattern.compile("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}");

		Matcher matcher = pattern.matcher(text);

		if (matcher.find()) {
			return matcher.group(); // first email found
		}

		return null;
	}

	// Add the job description
	@Transactional
	public JobDescription createJob(JobDescriptionRequestDTO dto) {

		try {
			JobDescription job = new JobDescription();
			job.setJobDescription(dto.getJobDescription());

			List<Skills> skills = dto.getSkills().stream().map(skillDto -> {
				Skills skill = new Skills();
				skill.setSkillName(skillDto.getSkillName());
				skill.setMandatory(skillDto.getMandatory());
				skill.setJobDescription(job);
				return skill;
			}).collect(Collectors.toList());

			job.setSkills(skills);

			return jobRepo.save(job); // cascade saves skills
		} catch (Exception e) {
			throw new JobCreationException("Unable to create job");
		}
	}

	public ResponseEntity<?> sendingMailToCandidate(String toMail) {
		try {
			SimpleMailMessage message = new SimpleMailMessage();
			message.setTo(toMail);
			message.setSubject("Your Profile has been Shortlisted");
			String successMail = emailHtmlLoader.successMail();
			message.setText(successMail);
			mailSender.send(message);
			return ResponseEntity.ok("mail send successfully");
		} catch (Exception e) {
			throw new JobCreationException("Failed to send the mail");
		}

	}
	
	public void sendingRejectMailToCandidate(String toMail) {
		try {
			SimpleMailMessage message = new SimpleMailMessage();
			message.setTo(toMail);
			message.setSubject("Application Status");
			String rejectMail = emailHtmlLoader.rejectionMail();
			message.setText(rejectMail);
			mailSender.send(message);
//			return ResponseEntity.ok("mail send successfully");
		} catch (Exception e) {
	        log.error("Failed to send rejection mail to {}", toMail, e);
//			throw new JobCreationException("Failed to send the mail");
		}

	}
	
}
