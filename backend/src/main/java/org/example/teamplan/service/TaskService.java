package org.example.teamplan.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.example.teamplan.dto.AvailableActionsResponse;
import org.example.teamplan.dto.MemberWorkloadResponse;
import org.example.teamplan.dto.ProgressResponse;
import org.example.teamplan.dto.TaskCreateRequest;
import org.example.teamplan.dto.TaskDetailResponse;
import org.example.teamplan.dto.TaskListResponse;
import org.example.teamplan.dto.TaskSummaryResponse;
import org.example.teamplan.dto.UserResponse;
import org.example.teamplan.entity.HistoryField;
import org.example.teamplan.entity.Task;
import org.example.teamplan.entity.TaskHistory;
import org.example.teamplan.entity.TaskSize;
import org.example.teamplan.entity.TaskStatus;
import org.example.teamplan.entity.TeamMember;
import org.example.teamplan.entity.User;
import org.example.teamplan.repository.TaskHistoryRepository;
import org.example.teamplan.repository.TaskRepository;
import org.example.teamplan.repository.TeamMemberRepository;
import org.example.teamplan.repository.TeamRepository;
import org.example.teamplan.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class TaskService {

    private static final ZoneId KOREA_ZONE = ZoneId.of("Asia/Seoul");

    private final UserRepository userRepository;
    private final TeamRepository teamRepository;
    private final TeamMemberRepository teamMemberRepository;
    private final TaskRepository taskRepository;
    private final TaskHistoryRepository taskHistoryRepository;

    // TODO: 업무 등록 (직접 구현). 규칙은 docs/api-spec.md 5.10, docs/erd.md 3.2
    //  1. 팀이 없거나 userId가 그 팀의 팀원이 아니면 404 TEAM_NOT_FOUND
    //  2. 담당자를 정했으면 그 팀의 팀원이고 탈퇴하지 않았는지 확인. 아니면 400 INVALID_ASSIGNEE
    //  3. 크기를 보내지 않았으면 MEDIUM
    //  4. TODO 상태, 버전 0으로 업무를 만든다. 등록한 사람은 userId, 담당자를 정했으면 hadAssignee는 true
    //  5. 저장한 뒤 toTaskDetail(저장한 업무, userId)로 바꿔 돌려준다
    //  제목과 설명의 공백과 글자 수는 TaskCreateRequest에서 이미 확인했다
    public TaskDetailResponse createTask(Long teamId, Long userId, TaskCreateRequest request) {
        throw new UnsupportedOperationException("Not implemented");
    

    public TaskListResponse getTeamTasks(Long teamId, Long userId) {
        if (teamRepository.findById(teamId).isEmpty()
                || !teamMemberRepository.existsByTeamIdAndUserId(teamId, userId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "TEAM_NOT_FOUND");
        }

        LocalDate today = LocalDate.now(KOREA_ZONE);
        List<Task> tasks = taskRepository.findByTeamId(teamId);
        List<User> teamUsers = findTeamUsers(teamId);

        List<TaskSummaryResponse> taskResponses = new ArrayList<>();
        for (Task task : sortTasks(tasks)) {
            taskResponses.add(toTaskSummary(task, userId, today));
        }

        return new TaskListResponse(
                today, toProgress(tasks), toMemberWorkloads(tasks, teamUsers), taskResponses);
    }

    // 이름순이고, 탈퇴한 사람은 맨 뒤에 둔다
    private List<User> findTeamUsers(Long teamId) {
        List<User> activeUsers = new ArrayList<>();
        List<User> withdrawnUsers = new ArrayList<>();
        for (TeamMember teamMember : teamMemberRepository.findByTeamId(teamId)) {
            User user = findUser(teamMember.getUserId());
            if (user.getWithdrawnAt() == null) {
                activeUsers.add(user);
            } else {
                withdrawnUsers.add(user);
            }
        }
        activeUsers.sort((first, second) -> first.getName().compareTo(second.getName()));
        activeUsers.addAll(withdrawnUsers);
        return activeUsers;
    }

    // 저장된 업무가 가리키는 사용자는 반드시 있어야 한다
    private User findUser(Long userId) {
        Optional<User> user = userRepository.findById(userId);
        if (user.isEmpty()) {
            throw new IllegalStateException("사용자를 찾을 수 없습니다. userId=" + userId);
        }
        return user.get();
    }

    // 남은 업무가 먼저, 끝난 업무가 다음이다
    private List<Task> sortTasks(List<Task> tasks) {
        List<Task> remainingTasks = new ArrayList<>();
        List<Task> endedTasks = new ArrayList<>();
        Map<Long, Instant> endedTimes = new HashMap<>();
        for (Task task : tasks) {
            if (isEnded(task)) {
                endedTasks.add(task);
                endedTimes.put(task.getId(), findEndedAt(task));
            } else {
                remainingTasks.add(task);
            }
        }

        remainingTasks.sort((first, second) -> compareByDueDate(first, second));
        // 최근에 끝난 순
        endedTasks.sort((first, second) ->
                endedTimes.get(second.getId()).compareTo(endedTimes.get(first.getId())));

        remainingTasks.addAll(endedTasks);
        return remainingTasks;
    }

    // 마감일이 빠른 순, 없으면 뒤, 같으면 먼저 등록한 순
    private int compareByDueDate(Task first, Task second) {
        if (first.getDueDate() == null && second.getDueDate() != null) {
            return 1;
        }
        if (first.getDueDate() != null && second.getDueDate() == null) {
            return -1;
        }
        if (first.getDueDate() != null && !first.getDueDate().equals(second.getDueDate())) {
            return first.getDueDate().compareTo(second.getDueDate());
        }
        int createdOrder = first.getCreatedAt().compareTo(second.getCreatedAt());
        if (createdOrder != 0) {
            return createdOrder;
        }
        return first.getId().compareTo(second.getId());
    }

    private TaskSummaryResponse toTaskSummary(Task task, Long userId, LocalDate today) {
        Integer daysLeft = calculateDaysLeft(task, today);
        return new TaskSummaryResponse(
                task.getId(), task.getTitle(), task.getStatus(), task.getSize(), task.getDueDate(),
                toAssignee(task), daysLeft, isOverdue(daysLeft), isDueSoon(daysLeft), findEndedAt(task),
                task.getCreatedAt(), task.getVersion(), toAvailableActions(task, userId));
    }

    // 업무 등록의 응답에 쓴다. 등록은 변경 기록을 남기지 않으므로 histories는 빈 목록이다
    private TaskDetailResponse toTaskDetail(Task task, Long userId) {
        Integer daysLeft = calculateDaysLeft(task, LocalDate.now(KOREA_ZONE));
        return new TaskDetailResponse(
                task.getId(), task.getTitle(), task.getDescription(), task.getStatus(), task.getSize(),
                task.getDueDate(), toAssignee(task), toUser(findUser(task.getCreatorId())),
                daysLeft, isOverdue(daysLeft), isDueSoon(daysLeft), findEndedAt(task),
                task.getCreatedAt(), task.getVersion(), toAvailableActions(task, userId), new ArrayList<>());
    }

    private UserResponse toAssignee(Task task) {
        if (task.getAssigneeId() == null) {
            return null;
        }
        return toUser(findUser(task.getAssigneeId()));
    }

    private UserResponse toUser(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getWithdrawnAt() != null);
    }

    // 마감일이 없거나 끝난 업무는 null
    private Integer calculateDaysLeft(Task task, LocalDate today) {
        if (task.getDueDate() == null || isEnded(task)) {
            return null;
        }
        return (int) ChronoUnit.DAYS.between(today, task.getDueDate());
    }

    private boolean isOverdue(Integer daysLeft) {
        return daysLeft != null && daysLeft < 0;
    }

    private boolean isDueSoon(Integer daysLeft) {
        return daysLeft != null && daysLeft >= 0 && daysLeft <= 3;
    }

    private boolean isEnded(Task task) {
        return task.getStatus() == TaskStatus.DONE || task.getStatus() == TaskStatus.DISCARDED;
    }

    // 완료·폐기한 업무의 마지막 상태 기록 시각. 끝나지 않은 업무는 null
    private Instant findEndedAt(Task task) {
        if (!isEnded(task)) {
            return null;
        }
        Instant endedAt = null;
        for (TaskHistory history : taskHistoryRepository.findByTaskId(task.getId())) {
            if (history.getField() == HistoryField.STATUS) {
                endedAt = history.getChangedAt();
            }
        }
        if (endedAt == null) {
            throw new IllegalStateException("끝난 업무에 상태 기록이 없습니다. taskId=" + task.getId());
        }
        return endedAt;
    }

    private AvailableActionsResponse toAvailableActions(Task task, Long userId) {
        boolean todo = task.getStatus() == TaskStatus.TODO;
        boolean review = task.getStatus() == TaskStatus.REVIEW;
        boolean assignee = userId.equals(task.getAssigneeId());
        boolean creator = userId.equals(task.getCreatorId());

        List<TaskStatus> allowedStatuses = new ArrayList<>();
        if (assignee) {
            allowedStatuses = findNextStatuses(task.getStatus());
        }

        boolean canDiscard = (assignee && !isEnded(task))
                || (task.getAssigneeId() == null && todo && creator);
        boolean canDelete = todo && creator && !task.isHadAssignee();

        return new AvailableActionsResponse(
                !isEnded(task), todo, todo || review, allowedStatuses, canDiscard, canDelete);
    }

    // 폐기는 별도 API이므로 넣지 않는다
    private List<TaskStatus> findNextStatuses(TaskStatus status) {
        List<TaskStatus> nextStatuses = new ArrayList<>();
        if (status == TaskStatus.TODO) {
            nextStatuses.add(TaskStatus.REVIEW);
            nextStatuses.add(TaskStatus.DOING);
        } else if (status == TaskStatus.REVIEW) {
            nextStatuses.add(TaskStatus.TODO);
            nextStatuses.add(TaskStatus.DOING);
        } else if (status == TaskStatus.DOING) {
            nextStatuses.add(TaskStatus.TODO);
            nextStatuses.add(TaskStatus.REVIEW);
            nextStatuses.add(TaskStatus.DONE);
            nextStatuses.add(TaskStatus.PAUSED);
        } else if (status == TaskStatus.PAUSED || status == TaskStatus.DONE) {
            nextStatuses.add(TaskStatus.DOING);
        }
        return nextStatuses;
    }

    private ProgressResponse toProgress(List<Task> tasks) {
        int donePoints = 0;
        int totalPoints = 0;
        for (Task task : tasks) {
            if (task.getStatus() == TaskStatus.DISCARDED) {
                continue;
            }
            totalPoints += getPoints(task.getSize());
            if (task.getStatus() == TaskStatus.DONE) {
                donePoints += getPoints(task.getSize());
            }
        }

        Double percent = null;
        if (totalPoints > 0) {
            percent = Math.round(donePoints * 1000.0 / totalPoints) / 10.0;
        }
        return new ProgressResponse(donePoints, totalPoints, percent);
    }

    private List<MemberWorkloadResponse> toMemberWorkloads(List<Task> tasks, List<User> teamUsers) {
        List<MemberWorkloadResponse> workloads = new ArrayList<>();
        for (User user : teamUsers) {
            int totalCount = 0;
            int totalPoints = 0;
            int remainingCount = 0;
            int remainingPoints = 0;
            for (Task task : tasks) {
                if (!user.getId().equals(task.getAssigneeId())
                        || task.getStatus() == TaskStatus.DISCARDED) {
                    continue;
                }
                totalCount++;
                totalPoints += getPoints(task.getSize());
                if (task.getStatus() != TaskStatus.DONE) {
                    remainingCount++;
                    remainingPoints += getPoints(task.getSize());
                }
            }
            // 탈퇴한 사람은 맡은 업무가 있을 때만 넣는다
            if (user.getWithdrawnAt() == null || totalCount > 0) {
                workloads.add(new MemberWorkloadResponse(
                        toUser(user), totalCount, totalPoints, remainingCount, remainingPoints));
            }
        }
        return workloads;
    }

    private int getPoints(TaskSize size) {
        if (size == TaskSize.SMALL) {
            return 1;
        }
        if (size == TaskSize.MEDIUM) {
            return 2;
        }
        return 3;
    }
}
