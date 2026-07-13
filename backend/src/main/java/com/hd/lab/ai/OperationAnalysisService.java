package com.hd.lab.ai;

import com.hd.lab.ai.dto.AiChatResponse;
import com.hd.lab.security.LoginUser;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Aggregates only permission-scoped, non-sensitive operational metrics for AI analysis. */
@Service
public class OperationAnalysisService {

    private final JdbcTemplate jdbcTemplate;

    public OperationAnalysisService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public AiChatResponse.Analysis analyze(LoginUser loginUser) {
        return analyze(loginUser, null);
    }

    public AiChatResponse.Analysis analyze(LoginUser loginUser, String module) {
        List<AiChatResponse.Metric> evidence = new ArrayList<>();
        List<String> scopes = new ArrayList<>();
        List<String> risks = new ArrayList<>();
        List<String> suggestions = new ArrayList<>();
        boolean globalScope = hasGlobalScope(loginUser);
        String targetModule = normalizeModule(module);

        if (includes(targetModule, "equipment") && canAccess(loginUser, "equipment:view")) {
            scopes.add("设备");
            long available = count("SELECT COUNT(*) FROM lab_equipment WHERE deleted = 0 AND status = 'available'");
            long pending = globalScope
                ? count("SELECT COUNT(*) FROM equipment_borrow WHERE deleted = 0 AND status = 'pending'")
                : count("SELECT COUNT(*) FROM equipment_borrow WHERE deleted = 0 AND status = 'pending' AND applicant_id = ?", loginUser.getUserId());
            long recent = count("SELECT COUNT(*) FROM equipment_borrow WHERE deleted = 0 AND created_at >= DATE_SUB(NOW(), INTERVAL 7 DAY)");
            evidence.add(metric("可用设备数", available, "当前实时状态"));
            evidence.add(metric(globalScope ? "待审批设备借用" : "本人待处理设备借用", pending, "当前实时状态"));
            evidence.add(metric("近7天设备借用申请", recent, "近7天"));
            addPendingRisk(risks, suggestions, globalScope ? "设备借用" : "本人设备借用", pending);
        }

        if (includes(targetModule, "rooms") && canAccess(loginUser, "room:view")) {
            scopes.add("场地");
            long open = count("SELECT COUNT(*) FROM lab_room WHERE deleted = 0 AND open_status = 'open'");
            long pending = globalScope
                ? count("SELECT COUNT(*) FROM room_reservation WHERE deleted = 0 AND status = 'pending'")
                : count("SELECT COUNT(*) FROM room_reservation WHERE deleted = 0 AND status = 'pending' AND applicant_id = ?", loginUser.getUserId());
            long recent = count("SELECT COUNT(*) FROM room_reservation WHERE deleted = 0 AND created_at >= DATE_SUB(NOW(), INTERVAL 7 DAY)");
            long conflicts = count("""
                SELECT COUNT(*) FROM room_reservation a
                INNER JOIN room_reservation b ON a.room_id = b.room_id AND a.id < b.id
                WHERE a.deleted = 0 AND b.deleted = 0
                  AND a.status IN ('pending', 'approved') AND b.status IN ('pending', 'approved')
                  AND a.start_time < b.end_time AND b.start_time < a.end_time
                """);
            evidence.add(metric("开放场地数", open, "当前实时状态"));
            evidence.add(metric(globalScope ? "待审批场地预约" : "本人待处理场地预约", pending, "当前实时状态"));
            evidence.add(metric("近7天场地预约申请", recent, "近7天"));
            evidence.add(metric("预约时段冲突", conflicts, "当前待处理/已通过预约"));
            addPendingRisk(risks, suggestions, globalScope ? "场地预约" : "本人场地预约", pending);
            if (conflicts > 0) {
                risks.add("发现 " + conflicts + " 组场地预约时段重叠，需要核对冲突记录。");
                suggestions.add("优先处理重叠时段的预约，必要时调整预约时间或场地。");
            }
        }

        if (includes(targetModule, "materials") && canAccess(loginUser, "material:view")) {
            scopes.add("耗材");
            long pending = globalScope
                ? count("SELECT COUNT(*) FROM material_apply WHERE deleted = 0 AND status = 'pending'")
                : count("SELECT COUNT(*) FROM material_apply WHERE deleted = 0 AND status = 'pending' AND applicant_id = ?", loginUser.getUserId());
            long lowStock = count("""
                SELECT COUNT(*) FROM material_item m
                WHERE m.deleted = 0
                  AND COALESCE((SELECT SUM(b.quantity) FROM material_batch b WHERE b.material_id = m.id AND b.deleted = 0), 0) <= m.warning_stock
                """);
            long recent = count("SELECT COUNT(*) FROM stock_flow WHERE created_at >= DATE_SUB(NOW(), INTERVAL 7 DAY)");
            evidence.add(metric(globalScope ? "待审批耗材申请" : "本人待处理耗材申请", pending, "当前实时状态"));
            evidence.add(metric("低库存耗材数", lowStock, "当前库存与预警阈值"));
            evidence.add(metric("近7天库存流水", recent, "近7天"));
            addPendingRisk(risks, suggestions, globalScope ? "耗材申请" : "本人耗材申请", pending);
            if (lowStock > 0) {
                risks.add("有 " + lowStock + " 项耗材达到或低于库存预警阈值。");
                suggestions.add("核对低库存耗材的补货计划，并在审批发放前确认可用库存。");
            }
        }

        if (includes(targetModule, "safety") && canAccess(loginUser, "safety:view")) {
            scopes.add("安全事件");
            long pending = count("SELECT COUNT(*) FROM safety_event WHERE deleted = 0 AND status = 'pending'");
            long assigned = count("SELECT COUNT(*) FROM safety_event WHERE deleted = 0 AND status = 'assigned'");
            long important = count("SELECT COUNT(*) FROM safety_event WHERE deleted = 0 AND status <> 'closed' AND level IN ('important', 'critical')");
            evidence.add(metric("待处理安全事件", pending, "当前实时状态"));
            evidence.add(metric("已指派安全事件", assigned, "当前实时状态"));
            evidence.add(metric("重要及以上未关闭事件", important, "当前实时状态"));
            if (pending + assigned > 0) {
                risks.add("当前有 " + (pending + assigned) + " 条未关闭安全事件，其中重要及以上 " + important + " 条。");
                suggestions.add("优先核查重要及以上安全事件，并跟进待处理、已指派事件的整改闭环。");
            }
        }

        if (includes(targetModule, "efficiency") && canAccess(loginUser, "efficiency:view")) {
            scopes.add("效能");
            LocalDate latest = latestSnapshotDate();
            long metricCount = latest == null ? 0 : count("SELECT COUNT(*) FROM metric_snapshot WHERE target_type = 'overall' AND target_id = 0 AND snapshot_date = ?", latest);
            long trendDays = count("SELECT COUNT(DISTINCT snapshot_date) FROM metric_snapshot WHERE target_type = 'overall' AND target_id = 0 AND snapshot_date >= DATE_SUB(CURDATE(), INTERVAL 6 DAY)");
            evidence.add(metric("最新效能快照指标数", metricCount, latest == null ? "暂无效能快照" : "快照日期 " + latest));
            evidence.add(metric("近7天效能快照天数", trendDays, "最近7天"));
            if (latest != null) {
                for (Map<String, Object> row : jdbcTemplate.queryForList("""
                    SELECT m.name, s.metric_value
                    FROM metric_snapshot s
                    INNER JOIN efficiency_metric m ON m.id = s.metric_id
                    WHERE m.deleted = 0 AND m.enabled = 1
                      AND s.target_type = 'overall' AND s.target_id = 0 AND s.snapshot_date = ?
                    ORDER BY m.id
                    """, latest)) {
                    evidence.add(metric("效能指标：" + row.get("name"), row.get("metric_value"), "快照日期 " + latest));
                }
            }
            if (trendDays == 0) {
                risks.add("最近7天没有可用的效能趋势快照。");
                suggestions.add("检查效能指标快照采集任务，确保趋势数据持续写入。");
            }
        }

        if (scopes.isEmpty()) {
            String targetLabel = targetModule == null ? "运营模块" : moduleLabel(targetModule);
            return new AiChatResponse.Analysis("当前账号没有可用于" + targetLabel + "分析的查看权限。", "统计范围：当前页面的" + targetLabel + "模块。",
                List.of(), List.of("未聚合任何未经授权的数据。"), List.of("请联系管理员开通相应模块的查看权限后再分析。"), List.of());
        }
        if (risks.isEmpty()) risks.add("当前已聚合指标中未发现待审批、库存预警、预约冲突或未关闭安全事件等异常信号。");
        if (suggestions.isEmpty()) suggestions.add("按当前节奏持续关注待办和近7天趋势，并在出现异常时复核对应业务记录。");
        return new AiChatResponse.Analysis(
            "已基于当前账号可访问的" + String.join("、", scopes) + "数据完成分析，共纳入 " + evidence.size() + " 项可核验指标。",
            "统计范围：当前页面聚焦“" + String.join("、", scopes) + "”模块；当前时点实时状态；趋势指标为最近7天。待审批数据" + (globalScope ? "为当前可访问的全局范围。" : "仅限当前账号本人申请范围。"),
            evidence, risks, suggestions, scopes
        );
    }

    private AiChatResponse.Metric metric(String name, Object value, String range) {
        return new AiChatResponse.Metric(name, value, range);
    }

    private void addPendingRisk(List<String> risks, List<String> suggestions, String name, long pending) {
        if (pending > 0) {
            risks.add(name + "待处理 " + pending + " 条。");
            suggestions.add("优先核验并处理" + name + "待办，避免积压影响资源使用。");
        }
    }

    private long count(String sql, Object... args) {
        Long value = jdbcTemplate.queryForObject(sql, Long.class, args);
        return value == null ? 0 : value;
    }

    private LocalDate latestSnapshotDate() {
        return jdbcTemplate.queryForObject("SELECT MAX(snapshot_date) FROM metric_snapshot", LocalDate.class);
    }

    private static boolean hasGlobalScope(LoginUser loginUser) {
        String type = loginUser.getUserType();
        return "admin".equals(type) || "manager".equals(type) || hasRole(loginUser, "ADMIN", "MANAGER");
    }

    private static boolean canAccess(LoginUser loginUser, String permission) {
        return hasGlobalScope(loginUser) || loginUser.getPermissions().contains(permission);
    }

    private static boolean includes(String targetModule, String module) {
        return targetModule == null || targetModule.equals(module);
    }

    private static String normalizeModule(String module) {
        if (module == null || module.isBlank() || "dashboard".equals(module)) return null;
        return switch (module) {
            case "room" -> "rooms";
            case "material" -> "materials";
            default -> module;
        };
    }

    private static String moduleLabel(String module) {
        return switch (module) {
            case "equipment" -> "设备";
            case "rooms" -> "场地";
            case "materials" -> "耗材";
            case "safety" -> "安全";
            case "efficiency" -> "效能";
            default -> "当前";
        };
    }

    private static boolean hasRole(LoginUser loginUser, String... roles) {
        return loginUser.getRoles().stream().map(role -> role.toUpperCase(Locale.ROOT)).anyMatch(role -> {
            for (String expected : roles) {
                if (role.equals(expected) || role.equals("ROLE_" + expected)) return true;
            }
            return false;
        });
    }
}
