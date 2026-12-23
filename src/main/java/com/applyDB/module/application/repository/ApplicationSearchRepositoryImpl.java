package com.applyDB.module.application.repository;

import com.applyDB.module.application.entity.Application;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import lombok.RequiredArgsConstructor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RequiredArgsConstructor
public class ApplicationSearchRepositoryImpl implements ApplicationSearchRepository {

    // Must match appCode() in the frontend. GREATEST stops lpad from cutting long numbers.
    private static final String INDEX_CODE =
            "'APP-' || lpad(CAST(a.app_index AS text), GREATEST(length(CAST(a.app_index AS text)), 3), '0')";

    private final EntityManager entityManager;

    @Override
    public long countMatching(ApplicationSearchCriteria criteria) {
        Map<String, Object> params = new HashMap<>();
        String sql = "SELECT count(*) FROM job_applications a" + where(criteria, params);

        Query query = entityManager.createNativeQuery(sql);
        params.forEach(query::setParameter);
        return ((Number) query.getSingleResult()).longValue();
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<Application> findMatching(ApplicationSearchCriteria criteria, int offset, int limit) {
        Map<String, Object> params = new HashMap<>();
        String sql = "SELECT a.* FROM job_applications a" + where(criteria, params)
                + " ORDER BY " + criteria.sort().expression()
                + (criteria.ascending() ? " ASC" : " DESC")
                + ", a.app_index DESC";

        Query query = entityManager.createNativeQuery(sql, Application.class);
        params.forEach(query::setParameter);
        return query.setFirstResult(offset).setMaxResults(limit).getResultList();
    }

    /** Builds only the conditions that are used. User input goes in as parameters, never as SQL. */
    private String where(ApplicationSearchCriteria criteria, Map<String, Object> params) {
        StringBuilder sql = new StringBuilder(" WHERE a.user_id = :userId");
        params.put("userId", criteria.userId());

        if (criteria.q() != null) {
            sql.append(" AND (a.company ILIKE :q")
                    .append(" OR a.position ILIKE :q")
                    .append(" OR a.schema_snapshot ->> 'templateName' ILIKE :q")
                    .append(" OR ").append(INDEX_CODE).append(" ILIKE :q)");
            params.put("q", contains(criteria.q()));
        }
        if (criteria.company() != null) {
            sql.append(" AND a.company ILIKE :company");
            params.put("company", contains(criteria.company()));
        }
        if (!criteria.statuses().isEmpty()) {
            sql.append(" AND a.status IN (:statuses)");
            params.put("statuses", criteria.statuses().stream().map(Enum::name).toList());
        }
        if (criteria.from() != null) {
            sql.append(" AND a.applied_date >= :from");
            params.put("from", criteria.from());
        }
        if (criteria.to() != null) {
            sql.append(" AND a.applied_date <= :to");
            params.put("to", criteria.to());
        }
        return sql.toString();
    }

    /** Backslash is PostgreSQL's default LIKE escape, so % and _ are matched literally. */
    private String contains(String value) {
        String escaped = value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + escaped + "%";
    }
}