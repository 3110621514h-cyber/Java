package edu.lab.cms.web;

import static edu.lab.cms.common.CmsError.require;

import edu.lab.cms.aspect.RequiresPermission;
import edu.lab.cms.common.Result;
import edu.lab.cms.dto.CategoryPageQuery;
import edu.lab.cms.service.AuditTrail;
import java.time.LocalDate;
import java.util.Map;
import javax.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/logs")
public class AuditController {
    private final AuditTrail audit;

    public AuditController(AuditTrail audit) {
        this.audit = audit;
    }

    @GetMapping
    @RequiresPermission("audit:read")
    public Result<Map<String, Object>> list(@Valid CategoryPageQuery page,
            @RequestParam(name = "actorId", required = false) Long actor,
            @RequestParam(name = "action", required = false) String action,
            @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(name = "until", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate until) {
        require(actor == null || actor > 0, 400, "操作者编号应为正整数");
        require(action == null || action.matches("[A-Z_]{1,64}"), 400, "动作编码无效");
        require(from == null || until == null || from.isBefore(until), 400, "结束日期须晚于开始日期");
        return Result.ok(audit.list(actor, action, from == null ? null : from.toString(),
                until == null ? null : until.toString(), page.getPage(), page.getSize()));
    }
}
