package edu.lab.cms.web;

import edu.lab.cms.common.Result;
import edu.lab.cms.service.SchemaProbe;
import java.util.Collections;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class StatusController {
    private final SchemaProbe probe;

    public StatusController(SchemaProbe probe) {
        this.probe = probe;
    }

    @GetMapping("/api/status")
    public Result<Map<String, Long>> getStatus() {
        return Result.ok(Collections.singletonMap(
                "enabledRootCategories", probe.countEnabledRootCategories()));
    }
}
