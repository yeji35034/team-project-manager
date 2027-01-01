package org.example.teamplan.repository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.example.teamplan.entity.User;
import org.springframework.stereotype.Repository;

@Repository
public class UserRepository {

    private final List<User> users = new ArrayList<>();

    public UserRepository() {
        users.add(new User(1L, "김하나", null));
        users.add(new User(2L, "박준서", null));
        users.add(new User(3L, "이서연", null));
        users.add(new User(4L, null, Instant.parse("2026-12-20T03:00:00Z")));   // 탈퇴한 사람
        users.add(new User(5L, "최민지", null));
    }

    public Optional<User> findById(Long id) {
        for (User user : users) {
            if (user.getId().equals(id)) {
                return Optional.of(user);
            }
        }
        return Optional.empty();
    }
}
