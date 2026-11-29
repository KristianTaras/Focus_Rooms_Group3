package hr.algebra.service;

import hr.algebra.dto.ParticipantResponse;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RoomPresenceTest {

    private final ParticipantResponse emma = new ParticipantResponse(1L, "emma_w");
    private final ParticipantResponse james = new ParticipantResponse(2L, "james_c");

    @Test
    void online_listsUsersOfThatRoomOnly() {
        RoomPresence presence = new RoomPresence();
        presence.add("s1", 10L, emma);
        presence.add("s2", 20L, james);

        assertThat(presence.online(10L)).containsExactly(emma);
        assertThat(presence.online(20L)).containsExactly(james);
    }

    @Test
    void userWithTwoTabs_isListedOnce() {
        RoomPresence presence = new RoomPresence();
        presence.add("s1", 10L, emma);
        presence.add("s2", 10L, emma);

        assertThat(presence.online(10L)).containsExactly(emma);
    }

    @Test
    void remove_returnsRoomAndRemovesSession() {
        RoomPresence presence = new RoomPresence();
        presence.add("s1", 10L, emma);
        presence.add("s2", 10L, james);

        assertThat(presence.remove("s1")).contains(10L);
        assertThat(presence.online(10L)).containsExactly(james);
        assertThat(presence.remove("unknown")).isEmpty();
    }

    @Test
    void clearRoom_removesEveryoneFromThatRoom() {
        RoomPresence presence = new RoomPresence();
        presence.add("s1", 10L, emma);
        presence.add("s2", 10L, james);
        presence.add("s3", 20L, james);

        presence.clearRoom(10L);

        assertThat(presence.online(10L)).isEmpty();
        assertThat(presence.online(20L)).containsExactly(james);
    }
}
