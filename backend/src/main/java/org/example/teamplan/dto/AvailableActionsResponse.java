package org.example.teamplan.dto;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.example.teamplan.entity.TaskStatus;

@Getter
@AllArgsConstructor
public class AvailableActionsResponse {
    private boolean canEdit;
    private boolean canClearAssignee;
    private boolean canClearDueDate;
    private List<TaskStatus> allowedStatuses;
    private boolean canDiscard;
    private boolean canDelete;
}
