package com.coderprofile.codeprofile_backend.models;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@Document(collection = "leetcode_contests")
public class LeetcodeContestPerformance {

    @Id
    private String id;

    @Indexed(unique = true)
    private String userId;

    private String leetcodeUsername;
    private String contestName;
    private Integer rank;
    private Integer rating;
    private Integer problemsSolved;
    private Long contestTime;

    @CreatedDate
    private LocalDateTime createdAt;
}
