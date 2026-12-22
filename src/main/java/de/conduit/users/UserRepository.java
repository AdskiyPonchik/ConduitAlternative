package de.conduit.users;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    @Query("select u from User u where lower(u.email) = lower(:email)")
    Optional<User> findByEmailIgnoreCase(@Param("email") String email);

    @Query("select u from User u where lower(u.username) = lower(:username)")
    Optional<User> findByUsernameIgnoreCase(@Param("username") String username);

    @Query("select u.role from User u where u.id = :id")
    Optional<UserRole> findRoleById(@Param("id") UUID id);

    boolean existsByRole(UserRole role);

    /**
     * Locks both accounts of a role change. The fixed order prevents a deadlock between
     * two administrators who change each other's role.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :actorId or lower(u.username) = lower(:username) order by u.id")
    List<User> findForRoleChange(@Param("actorId") UUID actorId, @Param("username") String username);
}
