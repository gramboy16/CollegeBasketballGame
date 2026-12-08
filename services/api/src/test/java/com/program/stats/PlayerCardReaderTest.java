package com.program.stats;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PlayerCardReaderTest {

    @Test
    void starsFollowTheRecruitingRank() {
        assertThat(PlayerCardReader.stars(null)).isZero();
        assertThat(PlayerCardReader.stars(1)).isEqualTo(5);
        assertThat(PlayerCardReader.stars(50)).isEqualTo(5);
        assertThat(PlayerCardReader.stars(51)).isEqualTo(4);
        assertThat(PlayerCardReader.stars(150)).isEqualTo(4);
        assertThat(PlayerCardReader.stars(151)).isEqualTo(3);
        assertThat(PlayerCardReader.stars(300)).isEqualTo(3);
        assertThat(PlayerCardReader.stars(301)).isEqualTo(2);
        assertThat(PlayerCardReader.stars(500)).isEqualTo(2);
    }
}
