package com.talesphere.service;

import com.talesphere.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.time.Duration;
import java.time.Instant;

/** Deletes accounts that stayed deactivated longer than the retention period. */
@Component
public class PurgeJob {
    private static final Logger log = LoggerFactory.getLogger(PurgeJob.class);
    private final UserRepository users;
    private final AccountService accounts;
    private final long days;

    public PurgeJob(UserRepository users, AccountService accounts, @Value("${app.account.retention-days}") long days) {
        this.users = users; this.accounts = accounts; this.days = days;
    }

    @Scheduled(cron = "0 0 3 * * *")
    public void run() {
        java.util.List<com.talesphere.entity.User> old = users.findByStatusAndDeactivatedAtBefore("DEACTIVATED", Instant.now().minus(Duration.ofDays(days)));
        old = old.stream().filter(u -> !"ROLE_ADMIN".equals(u.role)).toList(); // never purge an administrator
        old.forEach(accounts::purge);
        if (!old.isEmpty()) log.info("Purged {} accounts past the {}-day retention period.", old.size(), days);
    }
}
