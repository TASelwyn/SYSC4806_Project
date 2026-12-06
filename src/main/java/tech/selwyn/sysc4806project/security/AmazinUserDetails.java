package tech.selwyn.sysc4806project.security;

import lombok.Getter;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import tech.selwyn.sysc4806project.model.User;

import java.util.List;
import java.util.UUID;

/**
 * The logged-in user as Spring Security sees it.
 * Extends Spring's own User (username = email, password hash, role) and adds
 * our user's id and first name, so pages and the header can use them later.
 */
@Getter
public class AmazinUserDetails extends org.springframework.security.core.userdetails.User {
    private final UUID id;
    private final String firstName;

    public AmazinUserDetails(User user) {
        super(user.getEmail(), user.getPassword(),
                // RoleType values are already "ROLE_USER" / "ROLE_ADMIN",
                // which is the format Spring's hasRole("ADMIN") expects
                List.of(new SimpleGrantedAuthority(user.getRole().name())));
        this.id = user.getId();
        this.firstName = user.getFirstName();
    }
}
