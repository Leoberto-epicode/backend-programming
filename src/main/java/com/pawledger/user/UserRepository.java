package com.pawledger.user;

import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * User persistence.
 */
public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {

    /**
     * Loads a user and roles by email.
     *
     * @param email normalized email
     * @return user, or empty
     */
    @EntityGraph(attributePaths = "roles")
    Optional<User> findWithRolesByEmail(String email);

    /**
     * Loads a user and roles by id.
     *
     * @param id user id
     * @return user, or empty
     */
    @EntityGraph(attributePaths = "roles")
    Optional<User> findWithRolesById(Long id);

    /**
     * Returns whether an email is already stored.
     *
     * @param email normalized email
     * @return true when the email exists
     */
    boolean existsByEmail(String email);

    /**
     * Counts enabled users that have a role.
     *
     * @param role role name
     * @return count
     */
    @Query("""
            select count(distinct u) from User u
            join u.roles r
            where r.name = :role and u.enabled = true
            """)
    long countEnabledWithRole(@Param("role") RoleName role);
}
