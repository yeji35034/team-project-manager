package org.example.teamplan.entity;

import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class TaskHistory {
    private Long id;
    private Long taskId;
    private Long changedBy;
    private HistoryField field;
    private String oldValue;
    private String newValue;
    private Long oldAssigneeId;
    private Long newAssigneeId;
    private Instant changedAt;
}
