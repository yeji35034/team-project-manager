package org.example.teamplan.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class ProgressResponse {
    private int donePoints;
    private int totalPoints;
    private Double percent;   // totalPoints가 0이면 null
}
