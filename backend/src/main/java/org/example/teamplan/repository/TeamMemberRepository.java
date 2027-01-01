package org.example.teamplan.repository;

import java.util.ArrayList;
import java.util.List;
import org.example.teamplan.entity.TeamMember;
import org.springframework.stereotype.Repository;

@Repository
public class TeamMemberRepository {

    private final List<TeamMember> teamMembers = new ArrayList<>();

    public TeamMemberRepository() {
        teamMembers.add(new TeamMember(1L, 1L, 1L));
        teamMembers.add(new TeamMember(2L, 1L, 2L));
        teamMembers.add(new TeamMember(3L, 1L, 3L));
        teamMembers.add(new TeamMember(4L, 1L, 4L));   // 탈퇴해도 팀 소속은 남는다 [정책9]
        teamMembers.add(new TeamMember(5L, 2L, 5L));
    }

    // 탈퇴한 사람도 소속이 남아 있으면 true다
    public boolean existsByTeamIdAndUserId(Long teamId, Long userId) {
        for (TeamMember teamMember : teamMembers) {
            if (teamMember.getTeamId().equals(teamId) && teamMember.getUserId().equals(userId)) {
                return true;
            }
        }
        return false;
    }

    public List<TeamMember> findByTeamId(Long teamId) {
        List<TeamMember> foundMembers = new ArrayList<>();
        for (TeamMember teamMember : teamMembers) {
            if (teamMember.getTeamId().equals(teamId)) {
                foundMembers.add(teamMember);
            }
        }
        return foundMembers;
    }
}
