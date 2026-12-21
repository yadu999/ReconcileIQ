
package com.reconcileiq.system;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class SystemController {

    @GetMapping("/status")
    public Map<String, Object> getStatus() {

        return Map.of(
            "application", "ReconcileIQ API",
            "status", "UP",
            "version", "0.1.0"
        );
    }
}
