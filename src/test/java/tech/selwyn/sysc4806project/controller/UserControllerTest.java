package tech.selwyn.sysc4806project.controller;

import org.springframework.context.annotation.Import;
import tech.selwyn.sysc4806project.security.SecurityConfig;
import org.springframework.security.test.context.support.WithMockUser;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tech.selwyn.sysc4806project.dto.UserDto;
import tech.selwyn.sysc4806project.model.RoleType;
import tech.selwyn.sysc4806project.service.UserService;

import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UserController.class)
@Import(SecurityConfig.class) // use our real security rules
@WithMockUser // these endpoints need a logged-in user
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @Test
    void getUsersReturnsIdRoleAndFirstName() throws Exception {
        UUID adminId = UUID.fromString("ff471d55-aa94-4301-9476-947f77914498");
        UUID aliceId = UUID.fromString("e698b2f8-50e1-4e39-9e74-19ac607f75d4");
        when(userService.getAllUsers()).thenReturn(List.of(
                new UserDto(adminId, RoleType.ROLE_ADMIN, "Olivia"),
                new UserDto(aliceId, RoleType.ROLE_USER, "Alice")));

        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").value(adminId.toString()))
                .andExpect(jsonPath("$[0].role").value("ROLE_ADMIN"))
                .andExpect(jsonPath("$[0].firstName").value("Olivia"))
                .andExpect(jsonPath("$[1].firstName").value("Alice"))
                .andExpect(jsonPath("$[1].role").value("ROLE_USER"));
    }

    @Test
    void getUsersDoesNotExposeEmailOrLastName() throws Exception {
        when(userService.getAllUsers()).thenReturn(List.of(
                new UserDto(UUID.randomUUID(), RoleType.ROLE_USER, "Bob")));

        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").doesNotExist())
                .andExpect(jsonPath("$[0].lastName").doesNotExist());
    }

    @Test
    void getUsersReturnsEmptyListWhenThereAreNoUsers() throws Exception {
        when(userService.getAllUsers()).thenReturn(List.of());

        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }
}
