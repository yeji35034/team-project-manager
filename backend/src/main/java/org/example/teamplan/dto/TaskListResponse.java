package org.example.teamplan.dto;

import java.time.LocalDate;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class TaskListResponse {
    private LocalDate today;
    private ProgressResponse progress;
    private List<MemberWorkloadResponse> memberWorkloads;
    private List<TaskSummaryResponse> tasks;
}
