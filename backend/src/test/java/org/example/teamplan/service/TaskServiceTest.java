package org.example.teamplan.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import org.example.teamplan.dto.AvailableActionsResponse;
import org.example.teamplan.dto.MemberWorkloadResponse;
import org.example.teamplan.dto.TaskListResponse;
import org.example.teamplan.dto.TaskSummaryResponse;
import org.example.teamplan.entity.Task;
import org.example.teamplan.entity.TaskSize;
import org.example.teamplan.entity.TaskStatus;
import org.example.teamplan.repository.TaskHistoryRepository;
import org.example.teamplan.repository.TaskRepository;
import org.example.teamplan.repository.TeamMemberRepository;
import org.example.teamplan.repository.TeamRepository;
import org.example.teamplan.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class TaskServiceTest {

    private final TaskRepository taskRepository = new TaskRepository();
    private final TaskService taskService = new TaskService(new UserRepository(), new TeamRepository(),
            new TeamMemberRepository(), taskRepository, new TaskHistoryRepository());

    @Test
    void 남은_업무는_마감일순이고_끝난_업무는_최근에_끝난_순이다() {
        List<Long> ids = new ArrayList<>();
        for (TaskSummaryResponse task : taskService.getTeamTasks(1L, 1L).getTasks()) {
            ids.add(task.getId());
        }
        assertEquals(List.of(3L, 4L, 5L, 6L, 9L, 11L, 7L, 8L, 2L, 10L, 1L), ids);
    }

    @Test
    void 마감일이_같으면_먼저_등록한_업무가_앞이다() {
        LocalDate dueDate = LocalDate.now(ZoneId.of("Asia/Seoul")).minusDays(30);
        Instant createdAt = Instant.parse("2026-01-02T00:00:00Z");
        saveTodo(dueDate, createdAt);                                    // 13번
        saveTodo(dueDate, createdAt.minusSeconds(60));                   // 14번: 더 먼저 등록
        List<TaskSummaryResponse> tasks = taskService.getTeamTasks(1L, 1L).getTasks();
        assertEquals(14L, tasks.get(0).getId());
        assertEquals(13L, tasks.get(1).getId());
    }

    @Test
    void 마감일_당일은_지연이_아니고_다음_날부터_지연이다() {
        checkDueDate(3L, -2, true, false);
        checkDueDate(4L, -1, true, false);
        checkDueDate(5L, 0, false, true);
        checkDueDate(6L, 3, false, true);
        checkDueDate(9L, 5, false, false);
        checkDueDate(7L, null, false, false);
        checkDueDate(1L, null, false, false);
    }

    @Test
    void 끝난_업무에만_끝난_시각이_있다() {
        assertNotNull(findTask(1L, 1L).getEndedAt());
        assertNotNull(findTask(10L, 1L).getEndedAt());
        assertNull(findTask(3L, 1L).getEndedAt());
    }

    @Test
    void 할_수_있는_행동은_명세의_표와_같다() {
        // 업무, 보는 사람, canEdit, 담당자 비우기, 마감일 비우기, 바꿀 수 있는 상태, 폐기, 삭제
        checkActions(7L, 3L, true, true, true, List.of(TaskStatus.REVIEW, TaskStatus.DOING), true, false);
        checkActions(6L, 3L, true, false, true, List.of(TaskStatus.TODO, TaskStatus.DOING), true, false);
        checkActions(5L, 1L, true, false, false,
                List.of(TaskStatus.TODO, TaskStatus.REVIEW, TaskStatus.DONE, TaskStatus.PAUSED), true, false);
        checkActions(4L, 2L, true, false, false, List.of(TaskStatus.DOING), true, false);
        checkActions(4L, 1L, true, false, false, List.of(), false, false);   // 등록했지만 담당자가 아님
        checkActions(8L, 1L, true, true, true, List.of(), true, true);
        checkActions(9L, 2L, true, true, true, List.of(), true, false);      // 담당자가 있었음
        checkActions(8L, 2L, true, true, true, List.of(), false, false);
        checkActions(1L, 1L, false, false, false, List.of(TaskStatus.DOING), false, false);
        checkActions(1L, 2L, false, false, false, List.of(), false, false);
        checkActions(10L, 3L, false, false, false, List.of(), false, false);
    }

    @Test
    void 진행률은_폐기한_업무를_빼고_계산한다() {
        TaskListResponse response = taskService.getTeamTasks(1L, 1L);
        assertEquals(3, response.getProgress().getDonePoints());
        assertEquals(18, response.getProgress().getTotalPoints());
        assertEquals(16.7, response.getProgress().getPercent());
    }

    @Test
    void 업무량은_이름순이고_맡은_업무가_있는_탈퇴한_팀원은_뒤에_있다() {
        List<MemberWorkloadResponse> workloads = taskService.getTeamTasks(1L, 1L).getMemberWorkloads();
        assertEquals(4, workloads.size());
        checkWorkload(workloads.get(0), 1L, 3, 6, 2, 4);
        checkWorkload(workloads.get(1), 2L, 1, 2, 1, 2);
        checkWorkload(workloads.get(2), 3L, 2, 5, 2, 5);
        checkWorkload(workloads.get(3), 4L, 2, 2, 1, 1);
        assertNull(workloads.get(3).getMember().getName());
        assertTrue(workloads.get(3).getMember().isWithdrawn());
    }

    @Test
    void 저장한_업무가_목록에_나온다() {
        Task saved = saveTodo(null, Instant.now());
        assertEquals(13L, saved.getId());
        assertEquals("새 업무", findTask(13L, 1L).getTitle());
    }

    @Test
    void 소속되지_않은_팀과_없는_팀은_같은_오류다() {
        assertEquals("TEAM_NOT_FOUND", getErrorCode(2L, 1L));
        assertEquals("TEAM_NOT_FOUND", getErrorCode(99L, 1L));
        assertEquals("TEAM_NOT_FOUND", getErrorCode(1L, 5L));
    }

    private Task saveTodo(LocalDate dueDate, Instant createdAt) {
        return taskRepository.save(new Task(null, 1L, "새 업무", null, TaskStatus.TODO, null, dueDate,
                TaskSize.MEDIUM, 1L, false, createdAt, 0L));
    }

    private String getErrorCode(Long teamId, Long userId) {
        return assertThrows(ResponseStatusException.class,
                () -> taskService.getTeamTasks(teamId, userId)).getReason();
    }

    private TaskSummaryResponse findTask(Long taskId, Long userId) {
        for (TaskSummaryResponse task : taskService.getTeamTasks(1L, userId).getTasks()) {
            if (task.getId().equals(taskId)) {
                return task;
            }
        }
        throw new AssertionError("업무가 목록에 없습니다: " + taskId);
    }

    private void checkDueDate(Long taskId, Integer daysLeft, boolean overdue, boolean dueSoon) {
        TaskSummaryResponse task = findTask(taskId, 1L);
        assertEquals(daysLeft, task.getDaysLeft());
        assertEquals(overdue, task.isOverdue());
        assertEquals(dueSoon, task.isDueSoon());
    }

    private void checkActions(Long taskId, Long userId, boolean canEdit, boolean canClearAssignee,
            boolean canClearDueDate, List<TaskStatus> allowedStatuses, boolean canDiscard, boolean canDelete) {
        AvailableActionsResponse actions = findTask(taskId, userId).getAvailableActions();
        String message = "업무 " + taskId + ", 사용자 " + userId;
        assertEquals(canEdit, actions.isCanEdit(), message);
        assertEquals(canClearAssignee, actions.isCanClearAssignee(), message);
        assertEquals(canClearDueDate, actions.isCanClearDueDate(), message);
        assertEquals(allowedStatuses, actions.getAllowedStatuses(), message);
        assertEquals(canDiscard, actions.isCanDiscard(), message);
        assertEquals(canDelete, actions.isCanDelete(), message);
    }

    private void checkWorkload(MemberWorkloadResponse workload, Long userId, int totalCount, int totalPoints,
            int remainingCount, int remainingPoints) {
        assertEquals(userId, workload.getMember().getId());
        assertEquals(totalCount, workload.getTotalCount());
        assertEquals(totalPoints, workload.getTotalPoints());
        assertEquals(remainingCount, workload.getRemainingCount());
        assertEquals(remainingPoints, workload.getRemainingPoints());
    }
}
