package org.example.teamplan.dto;

import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.example.teamplan.entity.HistoryField;

@Getter
@AllArgsConstructor
public class TaskHistoryResponse {
    private Long id;
    private HistoryField field;
    private String oldValue;
    private String newValue;
    private UserResponse oldAssignee;
    private UserResponse newAssignee;
    private UserResponse changedBy;
    private Instant changedAt;
}
