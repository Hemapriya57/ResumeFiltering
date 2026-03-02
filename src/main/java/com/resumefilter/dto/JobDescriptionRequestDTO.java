package com.resumefilter.dto;

import java.util.List;

import lombok.Data;


@Data
public class JobDescriptionRequestDTO {
	
    private String jobDescription;
    private List<SkillRequestDTO> skills;
    
	public String getJobDescription() {
		return jobDescription;
	}
	public void setJobDescription(String jobDescription) {
		this.jobDescription = jobDescription;
	}
	public List<SkillRequestDTO> getSkills() {
		return skills;
	}
	public void setSkills(List<SkillRequestDTO> skills) {
		this.skills = skills;
	}
    
    
}

