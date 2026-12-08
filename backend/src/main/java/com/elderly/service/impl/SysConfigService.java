package com.elderly.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.elderly.entity.SysConfig;
import com.elderly.mapper.SysConfigMapper;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 系统参数配置服务：读取 sys_config 键值，内存缓存，后台修改后实时刷新。
 * TTS / AI 等模块通过本服务读取后台可配参数，未配置时回退 application.yml。
 */
@Service
@RequiredArgsConstructor
public class SysConfigService {

    public static final String SECRET_MASK = "******";

    private final SysConfigMapper sysConfigMapper;

    private final AtomicReference<Map<String, String>> cacheRef = new AtomicReference<>(Map.of());

    @PostConstruct
    public void load() {
        refresh();
    }

    /** 重新加载全部配置（原子切换快照，避免并发读到空缓存） */
    public void refresh() {
        List<SysConfig> list = sysConfigMapper.selectList(null);
        Map<String, String> fresh = new HashMap<>();
        for (SysConfig c : list) {
            if (c.getConfigKey() != null) {
                fresh.put(c.getConfigKey(), c.getConfigValue());
            }
        }
        cacheRef.set(Collections.unmodifiableMap(fresh));
    }

    public String get(String key) {
        return cacheRef.get().get(key);
    }

    public String get(String key, String defaultValue) {
        String v = cacheRef.get().get(key);
        return v == null || v.isEmpty() ? defaultValue : v;
    }

    public boolean getBool(String key, boolean defaultValue) {
        String v = cacheRef.get().get(key);
        return v == null || v.isEmpty() ? defaultValue : "true".equalsIgnoreCase(v) || "1".equals(v);
    }

    public double getDouble(String key, double defaultValue) {
        String v = cacheRef.get().get(key);
        if (v == null || v.isEmpty()) {
            return defaultValue;
        }
        try {
            return Double.parseDouble(v.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    public int getInt(String key, int defaultValue) {
        String v = cacheRef.get().get(key);
        if (v == null || v.isEmpty()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(v.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    /** 全部配置（内部使用） */
    public List<SysConfig> list() {
        return sysConfigMapper.selectList(new QueryWrapper<SysConfig>().orderByAsc("id"));
    }

    /** 全部配置（后台管理列表：对密钥类配置脱敏返回） */
    public List<SysConfig> listMasked() {
        List<SysConfig> raw = list();
        List<SysConfig> masked = new ArrayList<>(raw.size());
        for (SysConfig c : raw) {
            SysConfig copy = new SysConfig();
            copy.setId(c.getId());
            copy.setConfigKey(c.getConfigKey());
            copy.setConfigName(c.getConfigName());
            copy.setRemark(c.getRemark());
            copy.setUpdateTime(c.getUpdateTime());
            if (isSecretKey(c.getConfigKey()) && c.getConfigValue() != null && !c.getConfigValue().isBlank()) {
                copy.setConfigValue(SECRET_MASK);
            } else {
                copy.setConfigValue(c.getConfigValue());
            }
            masked.add(copy);
        }
        return masked;
    }

    public static boolean isSecretKey(String key) {
        if (key == null) {
            return false;
        }
        String lower = key.toLowerCase(Locale.ROOT);
        return lower.contains("key") || lower.contains("secret")
                || lower.contains("password") || lower.contains("token");
    }

    /** 更新单个配置 */
    public void update(String key, String value) {
        SysConfig config = sysConfigMapper.selectOne(
                new QueryWrapper<SysConfig>().eq("config_key", key));
        if (config == null) {
            throw new IllegalArgumentException("配置项不存在: " + key);
        }
        config.setConfigValue(value);
        sysConfigMapper.updateById(config);
        refresh();
    }

    /** 批量保存（事务保护；敏感配置提交脱敏占位符时保留原值） */
    @Transactional(rollbackFor = Exception.class)
    public void saveBatch(List<SysConfig> configs) {
        if (configs == null) {
            return;
        }
        for (SysConfig c : configs) {
            if (c.getConfigKey() == null) {
                continue;
            }
            SysConfig existing = sysConfigMapper.selectOne(
                    new QueryWrapper<SysConfig>().eq("config_key", c.getConfigKey()));
            if (existing == null) {
                if (isSecretKey(c.getConfigKey()) && SECRET_MASK.equals(c.getConfigValue())) {
                    c.setConfigValue("");
                }
                sysConfigMapper.insert(c);
            } else {
                if (!(isSecretKey(c.getConfigKey()) && SECRET_MASK.equals(c.getConfigValue()))) {
                    existing.setConfigValue(c.getConfigValue());
                }
                if (c.getConfigName() != null) {
                    existing.setConfigName(c.getConfigName());
                }
                if (c.getRemark() != null) {
                    existing.setRemark(c.getRemark());
                }
                sysConfigMapper.updateById(existing);
            }
        }
    }
}
