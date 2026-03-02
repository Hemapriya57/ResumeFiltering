package com.resumefilter.controller;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.resumefilter.dto.JobDescriptionRequestDTO;
import com.resumefilter.model.JobDescription;
import com.resumefilter.service.EmailSenderService;


@RestController
@RequestMapping("/mail")
public class EmailSenderController {

	@Autowired
	EmailSenderService emailSenderService;
	
    @PostMapping("/createjobdescription")
    public ResponseEntity<JobDescription> createJob(@RequestBody JobDescriptionRequestDTO request) {
        JobDescription savedJob = emailSenderService.createJob(request);
        return ResponseEntity.ok(savedJob);
    }

    @PostMapping(value = "/upload")
        public ResponseEntity<String> uploadResume(@RequestParam("file") MultipartFile file,@RequestParam("jobId") Long jobId) {

            if (file.isEmpty()) {
                return ResponseEntity.badRequest()
                        .body("Uploaded file is empty");
            }

            String fileName = file.getOriginalFilename();

            try (InputStream inputStream = file.getInputStream()) {
            	   System.out.println(inputStream);

           String result = emailSenderService.read(fileName,file,jobId);

                return ResponseEntity.ok(result);

            } catch (Exception e) { 
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body("Failed to process resume: " + e.getMessage());
            }
        }
    
    String s= "01011";
    int k = 2;
    public List<String> hasAllCodes(String s, int k) {

        List<String> arrList = new ArrayList<>();

        for (int i = 0; i < (1 << k); i++) {
            String binary = String.format("%" + k + "s",
                    Integer.toBinaryString(i)).replace(' ', '0');

            arrList.add(binary);
        }

        return arrList;   // ✅ returning ArrayList correctly
    }
    
}
