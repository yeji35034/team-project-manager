package org.example.teamplan.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.example.teamplan.entity.Team;
import org.springframework.stereotype.Repository;

@Repository
public class TeamRepository {

    private final List<Team> teams = new ArrayList<>();

    public TeamRepository() {
        teams.add(new Team(1L, "캡스톤 3조"));
        teams.add(new Team(2L, "다른 팀"));
    }

    public Optional<Team> findById(Long id) {
        for (Team team : teams) {
            if (team.getId().equals(id)) {
                return Optional.of(team);
            }
        }
        return Optional.empty();
    }
}
