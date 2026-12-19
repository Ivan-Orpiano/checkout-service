package com.accart.checkout;

import org.junit.jupiter.api.Test;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;

@Testcontainers(disabledWithoutDocker = true)
class MySqlCheckoutTests extends CheckoutServiceApplicationTests {
    @Container
    static final MySQLContainer MYSQL = new MySQLContainer("mysql:8.4").withDatabaseName("checkout_db");

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry properties) {
        properties.add("spring.datasource.url", MYSQL::getJdbcUrl);
        properties.add("spring.datasource.username", MYSQL::getUsername);
        properties.add("spring.datasource.password", MYSQL::getPassword);
    }

    @Test
    void onlyOneConcurrentCancellationSucceeds() throws Exception {
        var userId = UUID.randomUUID();
        var id = create(userId);
        var start = new CyclicBarrier(2);
        Callable<Integer> cancel = () -> {
            start.await(5, TimeUnit.SECONDS);
            return mvc.perform(patch("/api/checkouts/{id}/cancel", id).header("X-User-Id", userId))
                    .andReturn().getResponse().getStatus();
        };
        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(cancel);
            var second = executor.submit(cancel);
            assertThat(List.of(first.get(15, TimeUnit.SECONDS), second.get(15, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(200, 409);
        }
    }

    @Test
    void flywayCreatesCheckoutIndexesAndOnlyALocalItemForeignKey() {
        assertThat(jdbc.queryForObject("select database()", String.class)).isEqualTo("checkout_db");
        assertThat(jdbc.queryForList("select script from flyway_schema_history where success = 1", String.class))
                .contains("V1__create_checkout_tables.sql");
        assertThat(jdbc.queryForList("""
                select column_name from information_schema.statistics
                where table_schema = database() and table_name = 'checkouts' and seq_in_index = 1
                """, String.class)).contains("user_id", "status");
        assertThat(jdbc.queryForList("""
                select concat(table_name, '.', column_name, ' -> ', referenced_table_schema, '.',
                              referenced_table_name, '.', referenced_column_name)
                from information_schema.key_column_usage
                where table_schema = database() and table_name in ('checkouts', 'checkout_items')
                and referenced_table_name is not null
                """, String.class)).containsExactly("checkout_items.checkout_id -> checkout_db.checkouts.id");
    }
}
