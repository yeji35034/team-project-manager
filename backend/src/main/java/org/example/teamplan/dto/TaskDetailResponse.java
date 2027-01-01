package org.example.teamplan.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.example.teamplan.entity.TaskSize;
import org.example.teamplan.entity.TaskStatus;

@Getter
@AllArgsConstructor
public class TaskDetailResponse {
    private Long id;
    private String title;
    private String description;
    private TaskStatus status;
    private TaskSize size;
    private LocalDate dueDate;
    private UserResponse assignee;
    private UserResponse creator;
    private Integer daysLeft;
    private boolean overdue;
    private boolean dueSoon;
    private Instant endedAt;
    private Instant createdAt;
    private Long version;
    private AvailableActionsResponse availableActions;
    private List<TaskHistoryResponse> histories;
}
