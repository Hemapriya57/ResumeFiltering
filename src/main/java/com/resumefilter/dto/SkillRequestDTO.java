package com.resumefilter.dto;

import lombok.Data;

@Data
public class SkillRequestDTO {
	 private String skillName;
	 private Boolean mandatory;
	 public String getSkillName() {
		 return skillName;
	 }
	 public void setSkillName(String skillName) {
		 this.skillName = skillName;
	 }
	 public Boolean getMandatory() {
		 return mandatory;
	 }
	 public void setMandatory(Boolean mandatory) {
		 this.mandatory = mandatory;
	 }
	 
	 
}

