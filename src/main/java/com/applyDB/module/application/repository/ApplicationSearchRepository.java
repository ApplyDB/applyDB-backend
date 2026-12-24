package com.applyDB.module.application.repository;

import com.applyDB.module.application.entity.Application;

import java.util.List;

public interface ApplicationSearchRepository {

    long countMatching(ApplicationSearchCriteria criteria);

    List<Application> findMatching(ApplicationSearchCriteria criteria, int offset, int limit);
}