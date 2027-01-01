package org.example.teamplan.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.teamplan.config.DevUser;
import org.example.teamplan.dto.TaskCreateRequest;
import org.example.teamplan.dto.TaskDetailResponse;
import org.example.teamplan.dto.TaskListResponse;
import org.example.teamplan.service.TaskService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class TaskController {

    private final TaskService taskService;
    private final DevUser devUser;

    @PostMapping("/api/teams/{teamId}/tasks")
    public ResponseEntity<TaskDetailResponse> createTask(
            @PathVariable Long teamId, @Valid @RequestBody TaskCreateRequest request) {
        TaskDetailResponse response = taskService.createTask(teamId, devUser.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/api/teams/{teamId}/tasks")
    public ResponseEntity<TaskListResponse> getTeamTasks(@PathVariable Long teamId) {
        return ResponseEntity.ok(taskService.getTeamTasks(teamId, devUser.getId()));
    }
}
