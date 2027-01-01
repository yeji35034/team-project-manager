package org.example.teamplan.entity;

import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class User {
    private Long id;
    private String name;           // 탈퇴한 사람은 null
    private Instant withdrawnAt;   // 탈퇴하지 않았으면 null
}
