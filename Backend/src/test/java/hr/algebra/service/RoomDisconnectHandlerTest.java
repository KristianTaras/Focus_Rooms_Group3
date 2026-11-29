package hr.algebra.service;

import hr.algebra.controller.RoomSocketController;
import hr.algebra.dto.ParticipantResponse;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class RoomDisconnectHandlerTest {

    private final ScheduledExecutorService executor = mock(ScheduledExecutorService.class);
    private final RoomSocketController socket = mock(RoomSocketController.class);
    private final RoomPresence presence = new RoomPresence();
    private final ParticipantResponse emma = new ParticipantResponse(7L, "emma_w");

    private Runnable scheduledTask() {
        ArgumentCaptor<Runnable> task = ArgumentCaptor.forClass(Runnable.class);
        verify(executor).schedule(task.capture(), eq(10_000L), eq(TimeUnit.MILLISECONDS));
        return task.getValue();
    }

    @Test
    void disconnect_keepsUserDuringGracePeriod() {
        presence.add("s1", 5L, emma);
        RoomDisconnectHandler handler = new RoomDisconnectHandler(executor, presence, socket, 10_000);

        handler.onDisconnect("s1");

        assertThat(presence.online(5L)).containsExactly(emma);
        verify(socket, never()).broadcastPresence(anyLong());
    }

    @Test
    void afterGracePeriod_userIsRemovedAndOthersAreTold() {
        presence.add("s1", 5L, emma);
        RoomDisconnectHandler handler = new RoomDisconnectHandler(executor, presence, socket, 10_000);

        handler.onDisconnect("s1");
        scheduledTask().run();

        assertThat(presence.online(5L)).isEmpty();
        verify(socket).broadcastPresence(5L);
    }

    @Test
    void reconnectWithinGracePeriod_userStaysOnline() {
        presence.add("s1", 5L, emma);
        RoomDisconnectHandler handler = new RoomDisconnectHandler(executor, presence, socket, 10_000);

        handler.onDisconnect("s1");
        presence.add("s2", 5L, emma);   // same user joins again from a new connection
        scheduledTask().run();          // old connection is cleaned up

        assertThat(presence.online(5L)).containsExactly(emma);
    }

    @Test
    void withoutGracePeriod_userIsRemovedImmediately() {
        presence.add("s1", 5L, emma);
        RoomDisconnectHandler handler = new RoomDisconnectHandler(executor, presence, socket, 0);

        handler.onDisconnect("s1");

        assertThat(presence.online(5L)).isEmpty();
        verify(socket).broadcastPresence(5L);
    }

    @Test
    void disconnectOfSessionNotInAnyRoom_doesNothing() {
        RoomDisconnectHandler handler = new RoomDisconnectHandler(executor, presence, socket, 0);

        handler.onDisconnect("unknown");

        verify(socket, never()).broadcastPresence(anyLong());
    }
}
