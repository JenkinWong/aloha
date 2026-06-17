package com.aloha.common;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;

/**
 * 缓存版本号管理器 — 通用分代缓存失效组件。
 * <p>
 * 解决列表/分页缓存无法逐 key 删除的问题：每个业务模块维护一个版本号，
 * 写操作 INCR 版本号使旧 key 不可达，由 TTL 自然淘汰，实现 O(1) 批量失效。
 *
 * <h3>Key 格式</h3>
 * <pre>aloha:{module}:version:{bizId}</pre>
 *
 * <h3>使用示例</h3>
 * <pre>{@code
 * // 初始化
 * private static final Duration VERSION_TTL = Duration.ofHours(24);
 *
 * // 读：构建 key 时嵌入版本号
 * long ver = versionManager.getOrInit("coffee-bean", userId, VERSION_TTL);
 * String key = "aloha:coffee-bean:page:" + userId + ":v" + ver + ":" + queryHash;
 *
 * // 写：失效所有列表缓存
 * versionManager.invalidate("coffee-bean", userId);
 * }</pre>
 *
 * <h3>设计原则</h3>
 * <ul>
 *   <li>版本号 TTL 必须远大于关联列表缓存 TTL，避免版本号意外过期后命中旧缓存</li>
 *   <li>{@link #getOrInit(String, Long, Duration)} 内部用 Lua 保证 SETNX + GET 原子性</li>
 *   <li>旧版本 key 由 TTL 自然过期，无需 KEYS/SCAN 遍历删除</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CacheVersionManager {

    private static final String KEY_PREFIX = "aloha";

    private final StringRedisTemplate redisTemplate;

    /**
     * 原子获取或初始化版本号（Lua 脚本保证 SETNX + GET 原子性）。
     *
     * @param module 模块名（如 "coffee-bean"、"user"）
     * @param bizId  业务标识（如 userId）
     * @param ttl    版本号 TTL，应远大于关联列表缓存 TTL（建议 ≥24h）
     * @return 当前版本号（≥ 1）
     */
    public long getOrInit(String module, Long bizId, Duration ttl) {
        String key = buildKey(module, bizId);
        String lua = """
            local v = redis.call('GET', KEYS[1])
            if v then
                return tonumber(v)
            end
            redis.call('SET', KEYS[1], '1', 'EX', ARGV[1])
            return 1
            """;
        DefaultRedisScript<Long> script = new DefaultRedisScript<>(lua, Long.class);
        long version = redisTemplate.execute(script, List.of(key), String.valueOf(ttl.getSeconds()));
        log.debug("版本号获取: key={}, version={}", key, version);
        return version;
    }

    /**
     * 递增版本号，使该模块下所有旧版本列表缓存不可达。
     *
     * @param module 模块名
     * @param bizId  业务标识
     * @return 新版本号
     */
    public long invalidate(String module, Long bizId) {
        String key = buildKey(module, bizId);
        Long newVersion = redisTemplate.opsForValue().increment(key, 1);
        log.debug("版本号递增: key={}, newVersion={}", key, newVersion);
        return newVersion != null ? newVersion : 1L;
    }

    private String buildKey(String module, Long bizId) {
        return KEY_PREFIX + ":" + module + ":version:" + bizId;
    }
}
