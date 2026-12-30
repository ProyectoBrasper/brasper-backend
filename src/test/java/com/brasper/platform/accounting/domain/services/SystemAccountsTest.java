package com.brasper.platform.accounting.domain.services;

import static org.assertj.core.api.Assertions.assertThat;

import com.brasper.platform.accounting.domain.model.aggregates.LedgerAccount;
import com.brasper.platform.accounting.domain.model.valueobjects.AccountCode;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** The protected codes must follow the posting rules and the seed migrations, or a used account could go inactive. */
class SystemAccountsTest {

    @Test
    void protectsEveryAccountThePostingRulesUse() {
        Set<AccountCode> used = new HashSet<>();
        for (Field field : PostingRules.class.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers()) && field.getType() == AccountCode.class) {
                field.setAccessible(true);
                used.add((AccountCode) get(field));
            }
        }
        assertThat(used).isNotEmpty();
        assertThat(LedgerAccount.SYSTEM_CODES).containsAll(used);
    }

    @Test
    void protectsExactlyTheSeededAccounts() throws IOException {
        Pattern code = Pattern.compile("\\('(\\d+)'");
        Set<AccountCode> seeded = new HashSet<>();
        try (Stream<Path> files = Files.list(Path.of("src/main/resources/db/migration"))) {
            for (Path file : files.filter(f -> f.getFileName().toString().contains("__seed_")).toList()) {
                String sql = Files.readString(file);
                if (!sql.contains("ledger_accounts")) {
                    continue;
                }
                Matcher matcher = code.matcher(sql);
                while (matcher.find()) {
                    seeded.add(new AccountCode(matcher.group(1)));
                }
            }
        }
        assertThat(seeded).containsExactlyInAnyOrderElementsOf(LedgerAccount.SYSTEM_CODES);
        // Depreciation (68) and the tax return (4017) post to these outside the posting rules.
        assertThat(LedgerAccount.SYSTEM_CODES).contains(new AccountCode("68"), new AccountCode("4017"));
    }

    private static Object get(Field field) {
        try {
            return field.get(null);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }
}
