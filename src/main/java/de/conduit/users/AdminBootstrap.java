package de.conduit.users;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;

/**
 * Promotes one existing account to administrator at startup, only while there is no administrator.
 * Later role changes go through the API. The condition also means that a leftover setting
 * cannot promote somebody who takes over the username later.
 */
@Component
public class AdminBootstrap implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    private final UserRepository users;
    private final TransactionTemplate transactions;
    private final Clock clock;
    private final ConfigurableApplicationContext context;
    private final String username;

    public AdminBootstrap(UserRepository users, TransactionTemplate transactions, Clock clock,
                          ConfigurableApplicationContext context,
                          @Value("${conduit.admin.initial-username:}") String username) {
        this.users = users;
        this.transactions = transactions;
        this.clock = clock;
        this.context = context;
        this.username = username.strip();
    }

    @Override
    public void run(ApplicationArguments arguments) {
        // A demo reset closes the context before the remaining runners are called.
        if (username.isEmpty() || !context.isActive()) {
            return;
        }
        transactions.executeWithoutResult(status -> promote());
    }

    private void promote() {
        if (users.existsByRole(UserRole.ADMIN)) {
            return;
        }
        users.findByUsernameIgnoreCase(username).ifPresentOrElse(user -> {
            user.changeRole(UserRole.ADMIN, clock.instant());
            log.info("The configured initial account is now an administrator");
        }, () -> log.warn("The configured initial administrator does not exist. Register the account and restart."));
    }
}
