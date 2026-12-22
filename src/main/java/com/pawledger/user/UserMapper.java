package com.pawledger.user;

import com.pawledger.user.UserModels.UserResponse;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Maps users to response payloads.
 */
@Component
public final class UserMapper {

    /**
     * Creates the mapper.
     */
    public UserMapper() {
    }

    /**
     * Maps a user and an optional veterinarian profile.
     *
     * @param user account
     * @param profile veterinarian profile, or null
     * @return response
     */
    public UserResponse toResponse(User user, VeterinarianProfile profile) {
        List<String> roles = new ArrayList<>();
        for (Role role : user.getRoles()) {
            roles.add(role.getName().name());
        }
        roles.sort(String::compareTo);
        String licenseNumber = profile == null ? null : profile.getLicenseNumber();
        String specialization = profile == null ? null : profile.getSpecialization();
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                user.getPhone(),
                user.getRegisteredAt(),
                user.isEnabled(),
                List.copyOf(roles),
                user.getProfileImageKey() != null,
                licenseNumber,
                specialization
        );
    }
}
