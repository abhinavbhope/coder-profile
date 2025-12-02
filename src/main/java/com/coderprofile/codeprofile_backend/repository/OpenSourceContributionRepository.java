package com.coderprofile.codeprofile_backend.repository;

import com.coderprofile.codeprofile_backend.models.OpenSourceContribution;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.List;

@Repository
public interface OpenSourceContributionRepository extends MongoRepository<OpenSourceContribution, String> {

    Optional<OpenSourceContribution> findByJobId(String jobId);

    List<OpenSourceContribution> findAllByUserId(String userId);

    void deleteByUserId(String userId);
    Optional<OpenSourceContribution> findByUserId(String userId);


}
