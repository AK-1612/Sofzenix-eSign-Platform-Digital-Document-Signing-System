package com.sofzenix.esign.modules.admin;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.sofzenix.esign.modules.auth.AuthenticatedUser;
import com.sofzenix.esign.modules.auth.PlatformUser;
import com.sofzenix.esign.modules.auth.PlatformUserRepository;
import com.sofzenix.esign.modules.auth.UserRole;
import com.sofzenix.esign.modules.auth.UserStatus;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserManagementService {

    private final PlatformUserRepository userRepository;

    public UserManagementService(PlatformUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<UserSummary> listUsers(AuthenticatedUser actor) {
        return userRepository.findByOrganization_IdOrderByCreatedAtDesc(actor.organizationId())
                .stream()
                .map(UserSummary::from)
                .toList();
    }

    public record UserSummary(
            UUID id,
            String fullName,
            String email,
            String mobile,
            UserRole role,
            UserStatus status,
            Instant createdAt) {

        static UserSummary from(PlatformUser user) {
            return new UserSummary(
                    user.getId(),
                    user.getFullName(),
                    user.getEmail(),
                    user.getMobile(),
                    user.getRole(),
                    user.getStatus(),
                    user.getCreatedAt());
        }
    }
}
