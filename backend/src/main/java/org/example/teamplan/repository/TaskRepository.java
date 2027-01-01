package org.example.teamplan.repository;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import org.example.teamplan.entity.Task;
import org.example.teamplan.entity.TaskSize;
import org.example.teamplan.entity.TaskStatus;
import org.springframework.stereotype.Repository;

// 여러 요청이 동시에 들어올 수 있어 저장과 조회를 synchronized로 막는다
@Repository
public class TaskRepository {

    private final List<Task> tasks = new ArrayList<>();
    private Long nextId = 1L;

    public TaskRepository() {
        addSampleTasks();
    }

    // 새 업무에 번호를 붙여 저장한다
    public synchronized Task save(Task task) {
        task.assignId(nextId);
        nextId++;
        tasks.add(task);
        return task;
    }

    public synchronized List<Task> findByTeamId(Long teamId) {
        List<Task> foundTasks = new ArrayList<>();
        for (Task task : tasks) {
            if (task.getTeamId().equals(teamId)) {
                foundTasks.add(task);
            }
        }
        return foundTasks;
    }

    // 마감일은 서버를 켠 날을 기준으로 정한다. 완료·폐기한 업무의 기록은 TaskHistoryRepository에 있다
    private void addSampleTasks() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));

        addSample(1L, "주제 정하기", TaskStatus.DONE, 1L, today.minusDays(14), TaskSize.MEDIUM, 1L, true, 20, 2L);
        addSample(1L, "참고 서비스 조사", TaskStatus.DONE, 4L, today.minusDays(6), TaskSize.SMALL, 2L, true, 18, 2L);
        addSample(1L, "설문 정리", TaskStatus.DOING, 1L, today.minusDays(2), TaskSize.SMALL, 2L, true, 12, 1L);
        addSample(1L, "인터뷰 질문 작성", TaskStatus.PAUSED, 2L, today.minusDays(1), TaskSize.MEDIUM, 1L, true, 11, 2L);
        addSample(1L, "발표 자료 만들기", TaskStatus.DOING, 1L, today, TaskSize.LARGE, 2L, true, 10, 1L);
        addSample(1L, "홍보 문구 정하기", TaskStatus.REVIEW, 3L, today.plusDays(3), TaskSize.MEDIUM, 3L, true, 9, 1L);
        addSample(1L, "발표 연습", TaskStatus.TODO, 3L, null, TaskSize.LARGE, 1L, true, 8, 0L);
        addSample(1L, "회의록 정리", TaskStatus.TODO, null, null, TaskSize.SMALL, 1L, false, 7, 0L);
        // 담당자가 있었다가 비워진 업무
        addSample(1L, "예산표 정리", TaskStatus.TODO, null, today.plusDays(5), TaskSize.MEDIUM, 2L, true, 6, 1L);
        addSample(1L, "포스터 만들기", TaskStatus.DISCARDED, 3L, null, TaskSize.LARGE, 3L, true, 15, 1L);
        addSample(1L, "보고서 목차 정하기", TaskStatus.TODO, 4L, today.plusDays(7), TaskSize.SMALL, 2L, true, 13, 0L);
        addSample(2L, "다른 팀의 업무", TaskStatus.TODO, 5L, today.plusDays(1), TaskSize.MEDIUM, 5L, true, 3, 0L);
    }

    private void addSample(Long teamId, String title, TaskStatus status, Long assigneeId, LocalDate dueDate,
            TaskSize size, Long creatorId, boolean hadAssignee, int createdDaysAgo, Long version) {
        Instant createdAt = Instant.now().truncatedTo(ChronoUnit.SECONDS).minus(createdDaysAgo, ChronoUnit.DAYS);
        save(new Task(null, teamId, title, null, status, assigneeId, dueDate,
                size, creatorId, hadAssignee, createdAt, version));
    }
}
