package edu.lab.cms.service;

import edu.lab.cms.mapper.SchemaProbeMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SchemaProbe {
    private final SchemaProbeMapper mapper;

    public SchemaProbe(SchemaProbeMapper mapper) {
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public long countEnabledRootCategories() {
        return mapper.countEnabledRootCategories();
    }
}
