package org.example.teamplan.entity;

import java.time.Instant;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class Task {
    private Long id;               // 새 업무는 null로 만들고, 저장할 때 번호를 받는다
    private Long teamId;
    private String title;
    private String description;
    private TaskStatus status;
    private Long assigneeId;       // 담당자가 없으면 null
    private LocalDate dueDate;     // 마감일이 없으면 null
    private TaskSize size;
    private Long creatorId;
    private boolean hadAssignee;   // 담당자가 한 번이라도 있었는지
    private Instant createdAt;
    private Long version;

    public void assignId(Long id) {
        this.id = id;
    }
}
