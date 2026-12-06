package com.program.player;

import com.program.sim.Balance;
import com.program.web.ApiException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PlacesReaderTest {

    private final PlacesReader reader = new PlacesReader();

    @Test
    void theBuiltInPlacesFollowHighSchoolTalent() {
        Places places = reader.builtIn();
        assertThat(places.states().stream().map(Places.State::code).toList()).containsExactly(
                "AL", "AK", "AZ", "AR", "CA", "CO", "CT", "DE", "DC", "FL",
                "GA", "HI", "ID", "IL", "IN", "IA", "KS", "KY", "LA", "ME",
                "MD", "MA", "MI", "MN", "MS", "MO", "MT", "NE", "NV", "NH",
                "NJ", "NM", "NY", "NC", "ND", "OH", "OK", "OR", "PA", "RI",
                "SC", "SD", "TN", "TX", "UT", "VT", "VA", "WA", "WV", "WI",
                "WY"
        );

        assertThat(weight(places, "CA")).isEqualTo(28).isEqualTo(weight(places, "TX"));
        assertThat(weight(places, "CA")).isGreaterThan(weight(places, "FL"));
        assertThat(weight(places, "FL"))
                .isEqualTo(weight(places, "NY"))
                .isEqualTo(weight(places, "GA"))
                .isEqualTo(weight(places, "IL"))
                .isEqualTo(weight(places, "OH"))
                .isEqualTo(weight(places, "NC"))
                .isEqualTo(weight(places, "NJ"))
                .isEqualTo(weight(places, "IN"));
        assertThat(weight(places, "MD") + weight(places, "VA") + weight(places, "DC"))
                .isEqualTo(weight(places, "FL"));
        assertThat(weight(places, "IN"))
                .isGreaterThan(weight(places, "MO"))
                .isGreaterThan(weight(places, "MA"))
                .isGreaterThan(weight(places, "WI"));
        assertThat(weight(places, "PA"))
                .isEqualTo(weight(places, "MI"))
                .isLessThan(weight(places, "FL"))
                .isGreaterThan(weight(places, "IA"));
        assertThat(weight(places, "IA")).isEqualTo(4);
        for (String code : List.of("WY", "SD", "ME", "ND", "MT", "VT", "AK")) {
            assertThat(weight(places, code)).isEqualTo(1);
            assertThat(weight(places, code) * Balance.RECRUIT_RANK_SPARSE_DIVISOR)
                    .isLessThanOrEqualTo(weight(places, "CA"));
        }
        assertThat(weight(places, "DC") * Balance.RECRUIT_RANK_SPARSE_DIVISOR)
                .isGreaterThan(weight(places, "CA"));
        assertThat(cityWeight(places, "CA", "Los Angeles")).isGreaterThan(cityWeight(places, "CA", "Fresno"));
        assertThat(cityWeight(places, "IN", "Indianapolis")).isGreaterThan(cityWeight(places, "IN", "Marion"));
    }

    @Test
    void aSecondFileCanDescribeItsOwnWeights() {
        Places places = reader.read("""
                {
                  "states": [
                    {
                      "code": "CA",
                      "weight": 3,
                      "cities": [
                        { "name": "Los Angeles", "weight": 2 },
                        { "name": "Fresno", "weight": 1 }
                      ]
                    }
                  ]
                }
                """);

        assertThat(places.states()).hasSize(1);
        assertThat(places.weightOf("CA")).isEqualTo(3);
        assertThat(places.contains("CA", "Fresno")).isTrue();
    }

    @Test
    void aRepeatedStateCodeIsRejected() {
        assertThatThrownBy(() -> reader.read("""
                {
                  "states": [
                    { "code": "CA", "weight": 1, "cities": [ { "name": "Los Angeles", "weight": 1 } ] },
                    { "code": "CA", "weight": 1, "cities": [ { "name": "Oakland", "weight": 1 } ] }
                  ]
                }
                """))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("state code");
    }

    private static int weight(Places places, String code) {
        return places.weightOf(code);
    }

    private static int cityWeight(Places places, String code, String city) {
        return places.states().stream()
                .filter(state -> state.code().equals(code))
                .flatMap(state -> state.cities().stream())
                .filter(place -> place.name().equals(city))
                .mapToInt(Places.City::weight)
                .findFirst()
                .orElseThrow();
    }
}
