package com.mybudget.server.services.admin;

import com.mybudget.server.dto.admin.UserUsage;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UsageRankingTest {

    private static UserUsage user(String email, long transactions) {
        return UserUsage.of(email, email, "", true, 1, 2, 0, 0, transactions);
    }

    @Test
    void totalAddsEverything() {
        assertEquals(1 + 2 + 3 + 4 + 5, UserUsage.of("id", "a@x.se", "", true, 1, 2, 3, 4, 5).total());
    }

    @Test
    void mostRecordsFirstThenByEmail() {
        List<UserUsage> top = UsageRanking.top(
                List.of(user("b@x.se", 10), user("c@x.se", 500), user("a@x.se", 10)), 20);
        assertEquals(List.of("c@x.se", "a@x.se", "b@x.se"), top.stream().map(UserUsage::username).toList());
    }

    @Test
    void sizeIsKeptBetweenOneAndTheMax() {
        List<UserUsage> many = java.util.stream.IntStream.range(0, 150)
                .mapToObj(i -> user("u" + i + "@x.se", i)).toList();
        assertEquals(2, UsageRanking.top(many, 2).size());
        assertEquals(1, UsageRanking.top(many, 0).size());
        assertEquals(UsageRanking.MAX_SIZE, UsageRanking.top(many, 1000).size());
    }
}