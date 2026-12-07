package com.program.schools;

import com.program.web.ApiException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SchoolReaderTest {

    private final SchoolReader reader = new SchoolReader();

    @Test
    void theBuiltInSchoolsAreTheTenLakesSchoolsInFileOrder() {
        Schools schools = reader.builtIn();
        assertThat(schools.name()).isEqualTo("Lakes");
        assertThat(schools.conferences()).hasSize(1);
        assertThat(schools.conferences().get(0).name()).isEqualTo("Lakes Conference");

        var listed = schools.conferences().get(0).schools();
        assertThat(listed).hasSize(10);
        assertThat(listed.get(0).id()).isEqualTo("lakehaven-state");
        assertThat(listed.get(0).name()).isEqualTo("Lakehaven State");
        assertThat(listed.get(0).prestige()).isEqualTo(5);
        assertThat(listed.get(3).id()).isEqualTo("st-brigid");
        assertThat(listed.get(3).prestige()).isEqualTo(6);
        assertThat(listed.get(9).id()).isEqualTo("hearth-university");
        assertThat(schools.opponentAfter("hearth-university").id()).isEqualTo("lakehaven-state");
        assertThat(schools.opponentAfter("lakehaven-state").name()).isEqualTo("Red Clay");
    }

    @Test
    void theBuiltInFileListsEightOpponentsOutsideTheConference() {
        Schools schools = reader.builtIn();
        assertThat(schools.opponents()).extracting(School::id).containsExactly(
                "cedar-bend",
                "kingsport-am",
                "st-olive",
                "red-mesa",
                "holloway",
                "fort-sabine",
                "marrow-college",
                "east-quarry"
        );
        assertThat(schools.opponents()).extracting(School::name).containsExactly(
                "Cedar Bend",
                "Kingsport A&M",
                "St. Olive",
                "Red Mesa",
                "Holloway",
                "Fort Sabine",
                "Marrow College",
                "East Quarry"
        );
        assertThat(schools.opponents()).extracting(School::prestige).containsExactly(4, 3, 5, 2, 3, 4, 2, 6);

        var conferenceIds = schools.conferences().get(0).schools().stream().map(School::id).toList();
        assertThat(schools.opponents()).extracting(School::id).doesNotContainAnyElementsOf(conferenceIds);
        assertThatThrownBy(() -> schools.require("cedar-bend"))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Pick a school");
    }

    @Test
    void aSecondFileCanDescribeSeveralConferences() {
        Schools schools = reader.read("""
                {
                  "name": "Custom",
                  "conferences": [
                    {
                      "name": "East",
                      "schools": [
                        { "id": "blue", "name": "Blue", "prestige": 7 },
                        { "id": "gold", "name": "Gold", "prestige": 6 }
                      ]
                    },
                    {
                      "name": "West",
                      "schools": [
                        { "id": "red", "name": "Red", "prestige": 5 },
                        { "id": "green", "name": "Green", "prestige": 4 }
                      ]
                    }
                  ]
                }
                """);

        assertThat(schools.conferenceOf("red").name()).isEqualTo("West");
        assertThat(schools.opponentAfter("green").id()).isEqualTo("red");
        assertThat(schools.conferenceOf("blue").schools()).hasSize(2);
        assertThat(schools.opponents()).isEmpty();
    }

    @Test
    void aRepeatedSchoolIdIsRejected() {
        assertThatThrownBy(() -> reader.read("""
                {
                  "name": "Custom",
                  "conferences": [
                    {
                      "name": "East",
                      "schools": [
                        { "id": "blue", "name": "Blue", "prestige": 7 },
                        { "id": "blue", "name": "Gold", "prestige": 6 }
                      ]
                    }
                  ]
                }
                """))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("school id");
    }

    @Test
    void anOpponentCannotReuseAConferenceSchool() {
        assertThatThrownBy(() -> reader.read("""
                {
                  "name": "Custom",
                  "conferences": [
                    {
                      "name": "East",
                      "schools": [
                        { "id": "blue", "name": "Blue", "prestige": 7 },
                        { "id": "gold", "name": "Gold", "prestige": 6 }
                      ]
                    }
                  ],
                  "opponents": [
                    { "id": "blue", "name": "Other", "prestige": 3 }
                  ]
                }
                """))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("school id");

        assertThatThrownBy(() -> reader.read("""
                {
                  "name": "Custom",
                  "conferences": [
                    {
                      "name": "East",
                      "schools": [
                        { "id": "blue", "name": "Blue", "prestige": 7 },
                        { "id": "gold", "name": "Gold", "prestige": 6 }
                      ]
                    }
                  ],
                  "opponents": [
                    { "id": "other", "name": "Blue", "prestige": 3 }
                  ]
                }
                """))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("school name");
    }

    @Test
    void anOpponentIsCheckedLikeASchool() {
        assertThatThrownBy(() -> reader.read("""
                {
                  "name": "Custom",
                  "conferences": [
                    {
                      "name": "East",
                      "schools": [
                        { "id": "blue", "name": "Blue", "prestige": 7 },
                        { "id": "gold", "name": "Gold", "prestige": 6 }
                      ]
                    }
                  ],
                  "opponents": [
                    { "id": "other", "name": "Other", "prestige": 8 }
                  ]
                }
                """))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Prestige");
    }

    @Test
    void anUnknownKeyIsRejected() {
        assertThatThrownBy(() -> reader.read("""
                {
                  "name": "Custom",
                  "region": "north",
                  "conferences": [
                    {
                      "name": "East",
                      "schools": [
                        { "id": "blue", "name": "Blue", "prestige": 7 },
                        { "id": "gold", "name": "Gold", "prestige": 6 }
                      ]
                    }
                  ]
                }
                """))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("valid JSON");
    }
}
