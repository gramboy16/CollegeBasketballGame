package com.program.stats;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ScheduleRanksTest {

    @Test
    void theTopTenByRecordAreRankedAndATeamThatHasNotPlayedIsNot() {
        UUID idle = UUID.fromString("00000000-0000-0000-0000-000000000001");
        UUID best = UUID.fromString("00000000-0000-0000-0000-000000000002");
        UUID second = UUID.fromString("00000000-0000-0000-0000-000000000003");
        List<ScheduleRanks.Record> teams = List.of(
                new ScheduleRanks.Record(idle, "Idle", 0, 0),
                new ScheduleRanks.Record(second, "Second", 8, 2),
                new ScheduleRanks.Record(best, "Best", 10, 1)
        );
        Map<UUID, Integer> ranks = ScheduleRanks.of(teams);
        assertEquals(1, ranks.get(best));
        assertEquals(2, ranks.get(second));
        assertNull(ranks.get(idle));
    }
}
