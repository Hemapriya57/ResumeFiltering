package com.resumefilter.util;

import org.springframework.stereotype.Component;

@Component
public class EmailHtmlLoader {

	public String successMail() {
		String body =
		        "Dear Candidate,\n\n" +
		        "Greetings!\n\n" +
		        "Thank you for applying through our job portal.\n\n" +
		        "We are pleased to inform you that your profile has been " +
		        "shortlisted for the interview process.\n\n" +
		        "The interview process will consist of the following rounds:\n" +
		        "1. Technical Interview\n" +
		        "2. Managerial Interview\n" +
		        "3. HR Discussion\n\n" +
		        "Our HR team will contact you shortly with further details regarding the schedule.\n\n" +
		        "Best regards,\n" +
		        "HR Team";


	    return body;
	}

	public String rejectionMail() {

		String body =
		        "Dear Candidate,\n\n" +
		        "Greetings!\n\n" +
		        "Thank you for applying through our job portal and for taking the time to " +
		        "share your profile with us.\n\n" +
		        "After careful review, we regret to inform you that we will not be " +
		        "moving forward with your application at this time.\n\n" +
		        "Please note that this decision does not reflect your skills or experience, " +
		        "and we encourage you to apply for future opportunities with us.\n\n" +
		        "We wish you all the best in your job search.\n\n" +
		        "Warm regards,\n" +
		        "HR Team";


	    return body;
	}

         
}
