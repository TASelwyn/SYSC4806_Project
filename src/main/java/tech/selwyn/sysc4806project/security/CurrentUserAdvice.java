package tech.selwyn.sysc4806project.security;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Adds "currentUser" to the model of every page, so templates (the header,
 * and the security meta tags) know who is logged in.
 * currentUser is null when nobody is logged in.
 */
@ControllerAdvice
public class CurrentUserAdvice {

    @ModelAttribute("currentUser")
    public AmazinUserDetails currentUser(@AuthenticationPrincipal AmazinUserDetails user) {
        return user;
    }
}
