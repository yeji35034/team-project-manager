package org.example.teamplan.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.example.teamplan.entity.TaskSize;

@Getter
@NoArgsConstructor
public class TaskCreateRequest {

    @NotBlank(message = "제목을 입력해 주세요")
    @Size(max = 100, message = "제목은 100자까지 쓸 수 있습니다")
    private String title;

    @Size(max = 2000, message = "설명은 2,000자까지 쓸 수 있습니다")
    private String description;

    @Setter
    private Long assigneeId;

    @Setter
    private LocalDate dueDate;

    @Setter
    private TaskSize size;   // 보내지 않으면 null

    // 글자 수를 세기 전에 앞뒤 공백을 뺀다 [정책1]
    public void setTitle(String title) {
        this.title = title == null ? null : title.strip();
    }

    // 빈 설명은 null로 저장한다
    public void setDescription(String description) {
        this.description = description == null || description.isBlank() ? null : description.strip();
    }
}
