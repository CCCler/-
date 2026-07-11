package com.hd.lab.research.security;

import com.hd.lab.security.LoginUser;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component("researchAccess")
public class ResearchAccess {

    private static final Set<String> FULL_ACCESS_TYPES = Set.of("admin", "leader", "teacher", "researcher");
    private static final Set<String> ACTIVITY_TYPES = Set.of("admin", "leader", "manager", "teacher", "researcher");
    private static final Set<String> APPROVAL_TYPES = Set.of("admin", "leader", "manager");

    public boolean canAccess(Authentication authentication, String feature) {
        if (!(authentication != null && authentication.getPrincipal() instanceof LoginUser loginUser)) {
            return false;
        }
        String userType = loginUser.getUserType();
        return switch (feature) {
            case "projects", "minutes", "outputs" -> FULL_ACCESS_TYPES.contains(userType);
            case "activities", "activity-project-options" -> ACTIVITY_TYPES.contains(userType);
            case "activity-approval" -> APPROVAL_TYPES.contains(userType);
            default -> false;
        };
    }
}
