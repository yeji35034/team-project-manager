package org.example.teamplan.entity;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class TeamMember {
    private Long id;
    private Long teamId;
    private Long userId;
}
