package org.example.teamplan.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class MemberWorkloadResponse {
    private UserResponse member;
    private int totalCount;
    private int totalPoints;
    private int remainingCount;
    private int remainingPoints;
}
