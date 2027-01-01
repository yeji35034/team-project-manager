package org.example.teamplan.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class UserResponse {
    private Long id;
    private String name;   // 탈퇴한 사람은 null
    private boolean withdrawn;
}
