package org.example.teamplan.dto;

import java.time.Instant;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.example.teamplan.entity.TaskSize;
import org.example.teamplan.entity.TaskStatus;

@Getter
@AllArgsConstructor
public class TaskSummaryResponse {
    private Long id;
    private String title;
    private TaskStatus status;
    private TaskSize size;
    private LocalDate dueDate;
    private UserResponse assignee;   // 담당자가 없으면 null
    private Integer daysLeft;        // 마감일이 없거나 끝난 업무는 null
    private boolean overdue;
    private boolean dueSoon;
    private Instant endedAt;         // 끝나지 않은 업무는 null
    private Instant createdAt;
    private Long version;
    private AvailableActionsResponse availableActions;
}
