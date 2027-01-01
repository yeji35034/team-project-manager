package org.example.teamplan.repository;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import org.example.teamplan.entity.HistoryField;
import org.example.teamplan.entity.TaskHistory;
import org.example.teamplan.entity.TaskStatus;
import org.springframework.stereotype.Repository;

// 끝난 시각을 구하려고 조회만 한다. 기록을 남기는 기능은 아직 없다
@Repository
public class TaskHistoryRepository {

    private final List<TaskHistory> histories = new ArrayList<>();

    public TaskHistoryRepository() {
        addSample(1L, 1L, 1L, TaskStatus.TODO, TaskStatus.DOING, 16);
        addSample(2L, 1L, 1L, TaskStatus.DOING, TaskStatus.DONE, 14);
        addSample(3L, 2L, 4L, TaskStatus.TODO, TaskStatus.DOING, 12);
        addSample(4L, 2L, 4L, TaskStatus.DOING, TaskStatus.DONE, 5);
        addSample(5L, 10L, 3L, TaskStatus.TODO, TaskStatus.DISCARDED, 7);
    }

    // 먼저 남긴 기록부터 돌려준다
    public List<TaskHistory> findByTaskId(Long taskId) {
        List<TaskHistory> foundHistories = new ArrayList<>();
        for (TaskHistory history : histories) {
            if (history.getTaskId().equals(taskId)) {
                foundHistories.add(history);
            }
        }
        return foundHistories;
    }

    private void addSample(Long id, Long taskId, Long changedBy, TaskStatus oldStatus, TaskStatus newStatus,
            int changedDaysAgo) {
        Instant changedAt = Instant.now().truncatedTo(ChronoUnit.SECONDS).minus(changedDaysAgo, ChronoUnit.DAYS);
        histories.add(new TaskHistory(id, taskId, changedBy, HistoryField.STATUS,
                oldStatus.name(), newStatus.name(), null, null, changedAt));
    }
}
