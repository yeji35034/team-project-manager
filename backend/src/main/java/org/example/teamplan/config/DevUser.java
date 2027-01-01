package org.example.teamplan.config;

import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

// 로그인을 만들기 전까지 쓰는 로컬 전용 사용자. 번호는 application.yaml에서만 정한다
@Getter
@Component
public class DevUser {

    private final Long id;

    public DevUser(@Value("${teamplan.dev-user-id}") Long id) {
        this.id = id;
    }
}
