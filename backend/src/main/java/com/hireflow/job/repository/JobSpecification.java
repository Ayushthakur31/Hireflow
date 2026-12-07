package com.hireflow.job.repository;

import com.hireflow.entity.EmploymentType;
import com.hireflow.entity.JobStatus;
import com.hireflow.entity.WorkMode;
import com.hireflow.job.entity.Job;
import com.hireflow.job.entity.JobSkill;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class JobSpecification {

    private JobSpecification() {
    }

    public static Specification<Job> filterJobs(
            String keyword,
            List<String> skills,
            String location,
            EmploymentType employmentType,
            WorkMode workMode,
            Integer minExperience,
            Integer maxExperience,
            BigDecimal minSalary,
            BigDecimal maxSalary,
            Long companyId,
            JobStatus status) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (companyId != null) {
                predicates.add(cb.equal(root.get("company").get("id"), companyId));
            }
            if (keyword != null && !keyword.isBlank()) {
                String pattern = "%" + keyword.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), pattern),
                        cb.like(cb.lower(root.get("description")), pattern),
                        cb.like(cb.lower(root.get("company").get("name")), pattern)
                ));
            }
            if (location != null && !location.isBlank()) {
                String locPattern = "%" + location.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.like(cb.lower(root.get("location")), locPattern));
            }
            if (employmentType != null) {
                predicates.add(cb.equal(root.get("employmentType"), employmentType));
            }
            if (workMode != null) {
                predicates.add(cb.equal(root.get("workMode"), workMode));
            }
            if (minExperience != null) {
                predicates.add(cb.or(
                        cb.isNull(root.get("maxExperienceYears")),
                        cb.greaterThanOrEqualTo(root.get("maxExperienceYears"), minExperience)
                ));
            }
            if (maxExperience != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("minExperienceYears"), maxExperience));
            }
            if (minSalary != null) {
                predicates.add(cb.or(
                        cb.greaterThanOrEqualTo(root.get("salaryMax"), minSalary),
                        cb.greaterThanOrEqualTo(root.get("salaryMin"), minSalary)
                ));
            }
            if (maxSalary != null) {
                predicates.add(cb.or(
                        cb.isNull(root.get("salaryMin")),
                        cb.lessThanOrEqualTo(root.get("salaryMin"), maxSalary)
                ));
            }
            if (skills != null && !skills.isEmpty()) {
                List<String> normalized = skills.stream()
                        .filter(s -> s != null && !s.isBlank())
                        .map(s -> s.trim().toLowerCase(Locale.ROOT))
                        .distinct()
                        .toList();
                if (!normalized.isEmpty()) {
                    Subquery<Long> skillSubquery = query.subquery(Long.class);
                    Root<JobSkill> jsRoot = skillSubquery.from(JobSkill.class);
                    skillSubquery.select(jsRoot.get("job").get("id"))
                            .where(
                                    cb.equal(jsRoot.get("job").get("id"), root.get("id")),
                                    jsRoot.get("skill").get("normalizedName").in(normalized)
                            );
                    predicates.add(cb.exists(skillSubquery));
                }
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
