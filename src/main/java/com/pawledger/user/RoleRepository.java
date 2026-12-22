package com.pawledger.user;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Role persistence.
 */
public interface RoleRepository extends JpaRepository<Role, Long> {

    /**
     * Finds a role by name.
     *
     * @param name role name
     * @return role, or empty
     */
    Optional<Role> findByName(RoleName name);
}
