package edu.lab.cms.mapper;

import edu.lab.cms.dto.CmsInput.CategoryForm;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.*;

public interface ContentCategoryMapper {
    String COLUMNS = "id,parent_id AS parentId,slug,name,sort_order AS sortOrder,enabled";
    String ACTIVE = "WITH RECURSIVE active_category(id) AS (" +
            "SELECT id FROM cms_category WHERE parent_id IS NULL AND enabled=1 UNION ALL " +
            "SELECT c.id FROM cms_category c JOIN active_category a ON c.parent_id=a.id WHERE c.enabled=1) ";

    @Select("SELECT " + COLUMNS + " FROM cms_category ORDER BY sort_order,id")
    List<Map<String, Object>> all();

    @Select(ACTIVE + "SELECT " + COLUMNS + " FROM cms_category WHERE id IN (SELECT id FROM active_category) ORDER BY sort_order,id")
    List<Map<String, Object>> visible();

    @Select("SELECT " + COLUMNS + " FROM cms_category ORDER BY id FOR UPDATE")
    List<Map<String, Object>> locked();

    @Select("SELECT id FROM cms_category WHERE slug=#{slug}")
    Long idOf(String slug);

    @Insert("INSERT INTO cms_category(parent_id,name,slug,sort_order,enabled) " +
            "VALUES(#{parentId},#{name},#{slug},#{sortOrder},#{enabled})")
    int create(CategoryForm form);

    @Update("UPDATE cms_category SET parent_id=#{form.parentId},name=#{form.name},slug=#{form.slug}," +
            "sort_order=#{form.sortOrder},enabled=#{form.enabled},updated_at=CURRENT_TIMESTAMP(6) WHERE id=#{id}")
    int update(@Param("id") long id, @Param("form") CategoryForm form);

    @Delete("DELETE FROM cms_category WHERE id=#{id}")
    int delete(long id);
}
