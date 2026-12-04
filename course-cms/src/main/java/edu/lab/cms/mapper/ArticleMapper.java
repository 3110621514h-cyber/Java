package edu.lab.cms.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import edu.lab.cms.dto.ArticleQuery;
import edu.lab.cms.dto.CmsInput.ArticleForm;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.*;

public interface ArticleMapper {
    long count(@Param("query") ArticleQuery query, @Param("scope") String scope, @Param("actor") Long actor);

    List<Map<String, Object>> list(Page<Map<String, Object>> page, @Param("query") ArticleQuery query,
                                 @Param("scope") String scope, @Param("actor") Long actor);

    Map<String, Object> detail(@Param("id") long id, @Param("publishedOnly") boolean publishedOnly);

    @Select("SELECT id,category_id AS categoryId,author_id AS authorId,status,version " +
            "FROM cms_article WHERE id=#{id} AND deleted=0")
    Map<String, Object> current(long id);

    @Insert("INSERT INTO cms_article(category_id,author_id,title,body) VALUES(#{form.categoryId},#{author},#{form.title},#{form.body})")
    @Options(useGeneratedKeys = true, keyProperty = "key.id")
    int create(@Param("author") long author, @Param("form") ArticleForm form, @Param("key") Map<String, Object> key);

    @Update("UPDATE cms_article SET category_id=#{form.categoryId},title=#{form.title},body=#{form.body},status='DRAFT'," +
            "reviewer_id=NULL,published_at=NULL,version=version+1,updated_at=CURRENT_TIMESTAMP(6) " +
            "WHERE id=#{id} AND deleted=0 AND author_id=#{actor} AND version=#{form.version} AND status IN ('DRAFT','REJECTED','OFFLINE')")
    int edit(@Param("id") long id, @Param("actor") long actor, @Param("form") ArticleForm form);

    @Update("UPDATE cms_article SET status=#{next},reviewer_id=COALESCE(#{reviewer},reviewer_id)," +
            "published_at=CASE WHEN #{next}='PUBLISHED' THEN CURRENT_TIMESTAMP(6) ELSE published_at END," +
            "version=version+1,updated_at=CURRENT_TIMESTAMP(6) WHERE id=#{id} AND deleted=0 AND status=#{previous} AND version=#{version}")
    int transition(@Param("id") long id, @Param("version") int version, @Param("previous") String previous,
                   @Param("next") String next, @Param("reviewer") Long reviewer);

    @Update("UPDATE cms_article SET deleted=1,version=version+1,updated_at=CURRENT_TIMESTAMP(6) " +
            "WHERE id=#{id} AND author_id=#{actor} AND deleted=0 AND version=#{version} AND status IN ('DRAFT','REJECTED','OFFLINE')")
    int delete(@Param("id") long id, @Param("actor") long actor, @Param("version") int version);
}
