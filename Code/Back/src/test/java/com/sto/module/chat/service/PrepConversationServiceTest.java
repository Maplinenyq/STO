package com.sto.module.chat.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.ZSetOperations;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PrepConversationServiceTest {

    private final Map<String, String> store = new HashMap<>();
    private final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();
    private StringRedisTemplate redis;
    private ZSetOperations<String, String> zsets;
    private PrepConversationService service;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        redis = mock(StringRedisTemplate.class);
        ValueOperations<String, String> values = mock(ValueOperations.class);
        zsets = mock(ZSetOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        when(redis.opsForZSet()).thenReturn(zsets);
        when(values.get(anyString())).thenAnswer(inv -> store.get(inv.getArgument(0)));
        doAnswer(inv -> {
            store.put(inv.getArgument(0), inv.getArgument(1));
            return null;
        }).when(values).set(anyString(), anyString(), any(Duration.class));
        when(redis.delete(anyString())).thenAnswer(inv -> store.remove(inv.getArgument(0)) != null);
        when(redis.delete(anyList())).thenAnswer(inv -> {
            @SuppressWarnings("unchecked")
            List<String> keys = inv.getArgument(0);
            long removed = 0;
            for (String key : keys) {
                if (store.remove(key) != null) {
                    removed++;
                }
            }
            return removed;
        });
        when(redis.keys(anyString())).thenReturn(Set.of());
        when(zsets.reverseRange(anyString(), anyLong(), anyLong())).thenReturn(Set.of());
        when(zsets.add(anyString(), anyString(), anyDouble())).thenReturn(true);
        service = new PrepConversationService(redis, mapper);
    }

    @Test
    void shouldRecoverLegacyOwnerAndRespectUserScope() throws Exception {
        store.put("sto:prep:conv:conv-a", meta("conv-a", 1L, 92L));
        when(redis.keys("sto:prep:user:*")).thenReturn(Set.of("sto:prep:user:1", "sto:prep:user:2"));
        when(zsets.reverseRange("sto:prep:user:1", 0, 49)).thenReturn(Set.of("conv-a"));
        when(zsets.score("sto:prep:user:1", "conv-a")).thenReturn(100.0);
        when(zsets.reverseRange("sto:prep:user:2", 0, 49)).thenReturn(Set.of());

        assertThat(service.ownerConversationId(92L)).isEqualTo("conv-a");
        assertThat(store).containsEntry("sto:prep:courseware-owner:92", "conv-a");
        assertThat(service.ownedConversationId(1L, 92L)).isEqualTo("conv-a");
        assertThat(service.ownedConversationId(2L, 92L)).isNull();
    }

    @Test
    void shouldNotStealCoursewareOwnedByAnotherConversation() throws Exception {
        store.put("sto:prep:conv:conv-a", meta("conv-a", 1L, 92L));
        store.put("sto:prep:conv:conv-b", meta("conv-b", 1L, 92L));
        store.put("sto:prep:courseware-owner:92", "conv-a");

        service.bindContext("conv-b", 1L, 92L, null, null, "t", "t");

        assertThat(store).containsEntry("sto:prep:courseware-owner:92", "conv-a");
    }

    @Test
    void shouldReleaseOldCoursewareOwnerWhenRebinding() throws Exception {
        store.put("sto:prep:conv:conv-a", meta("conv-a", 1L, 92L));
        store.put("sto:prep:courseware-owner:92", "conv-a");

        service.bindContext("conv-a", 1L, 101L, null, null, "t", "t");

        assertThat(store).doesNotContainKey("sto:prep:courseware-owner:92");
        assertThat(store).containsEntry("sto:prep:courseware-owner:101", "conv-a");
    }

    @Test
    void shouldReleaseOwnerWhenConversationDeleted() throws Exception {
        store.put("sto:prep:conv:conv-a", meta("conv-a", 1L, 92L));
        store.put("sto:prep:courseware-owner:92", "conv-a");

        assertThat(service.delete("conv-a", 1L)).isTrue();

        assertThat(store).doesNotContainKey("sto:prep:courseware-owner:92");
        assertThat(store).doesNotContainKey("sto:prep:conv:conv-a");
    }

    private String meta(String id, long userId, Long coursewareId) throws Exception {
        Map<String, Object> meta = new HashMap<>();
        meta.put("conversationId", id);
        meta.put("userId", userId);
        meta.put("title", "t");
        meta.put("topic", "t");
        meta.put("coursewareId", coursewareId);
        meta.put("teacherId", null);
        meta.put("scene", null);
        meta.put("createdAt", null);
        meta.put("updatedAt", null);
        return mapper.writeValueAsString(meta);
    }
}
