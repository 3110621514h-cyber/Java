package edu.lab.cms.mapper;

import org.apache.ibatis.annotations.Select;

public interface SchemaProbeMapper {
    @Select("SELECT COUNT(*) FROM cms_category WHERE parent_id IS NULL AND enabled = TRUE")
    long countEnabledRootCategories();
}
