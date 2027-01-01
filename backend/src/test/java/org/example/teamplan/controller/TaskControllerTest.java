package org.example.teamplan.controller;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class TaskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void 목록_응답의_필드와_형식은_명세와_같다() throws Exception {
        mockMvc.perform(get("/api/teams/1/tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.keys()", containsInAnyOrder("today", "progress", "memberWorkloads", "tasks")))
                .andExpect(jsonPath("$.today", matchesPattern("\\d{4}-\\d{2}-\\d{2}")))
                .andExpect(jsonPath("$.tasks[0].keys()", containsInAnyOrder("id", "title", "status", "size",
                        "dueDate", "assignee", "daysLeft", "overdue", "dueSoon", "endedAt", "createdAt",
                        "version", "availableActions")))
                .andExpect(jsonPath("$.tasks[0].status").value("DOING"))
                .andExpect(jsonPath("$.tasks[0].dueDate", matchesPattern("\\d{4}-\\d{2}-\\d{2}")))
                .andExpect(jsonPath("$.tasks[0].createdAt", matchesPattern("\\d{4}-\\d{2}-\\d{2}T[\\d:]+Z")))
                .andExpect(jsonPath("$.tasks[0].endedAt", nullValue()))
                .andExpect(jsonPath("$.tasks[0].availableActions.keys()", containsInAnyOrder("canEdit",
                        "canClearAssignee", "canClearDueDate", "allowedStatuses", "canDiscard", "canDelete")));
    }

    @Test
    void 볼_수_없는_팀은_모두_같은_404다() throws Exception {
        String[] teamIds = {"2", "99", "abc"};
        for (String teamId : teamIds) {
            mockMvc.perform(get("/api/teams/" + teamId + "/tasks"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("TEAM_NOT_FOUND"))
                    .andExpect(jsonPath("$.message").value("볼 수 없는 팀입니다."))
                    .andExpect(jsonPath("$.fieldErrors").isEmpty());
        }
    }

    @Test
    void 잘못된_등록_입력은_칸별_오류로_답한다() throws Exception {
        checkInvalid("{}", "title");
        checkInvalid("{\"title\":\"   \"}", "title");
        checkInvalid("{\"title\":\"" + "가".repeat(101) + "\"}", "title");
        checkInvalid("{\"title\":\"제목\",\"description\":\"" + "가".repeat(2001) + "\"}", "description");
        checkInvalid("{\"title\":\"제목\",\"dueDate\":\"2026-02-30\"}", "dueDate");
        checkInvalid("{\"title\":\"제목\",\"size\":\"HUGE\"}", "size");
        checkInvalid("{\"title\":\"제목\",\"size\":1}", "size");
        checkInvalid("{\"title\":\"제목\",\"assigneeId\":\"abc\"}", "assigneeId");
    }

    @Test
    void 읽을_수_없는_본문은_400이다() throws Exception {
        mockMvc.perform(post("/api/teams/1/tasks").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void 없는_주소와_지원하지_않는_메서드는_500이_아니다() throws Exception {
        mockMvc.perform(get("/api/none")).andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/teams/1/tasks")).andExpect(status().isMethodNotAllowed());
    }

    private void checkInvalid(String body, String field) throws Exception {
        mockMvc.perform(post("/api/teams/1/tasks").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.length()").value(1))
                .andExpect(jsonPath("$.fieldErrors[0].field").value(field));
    }
}
