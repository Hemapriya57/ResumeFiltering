package com.resumefilter.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.resumefilter.model.Skills;

@Repository
public interface SkillsRepository extends JpaRepository<Skills,Long> {
	List<Skills> findByJobDescription_JobId(Long jobId);
}
