package com.coderprofile.codeprofile_backend.DTO;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class ProblemTopicDto {
    private String topicName;
    private String topicSlug;
    private Integer solvedCount;
}
